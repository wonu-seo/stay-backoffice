const STATUS_NAMES = { PENDING: '결제 대기', CONFIRMED: '확정', CANCELED: '취소', EXPIRED: '만료' };

export const statusName = status => STATUS_NAMES[status] ?? status;
export const won = amount => `${amount.toLocaleString('ko-KR')}원`;
export const dateTime = value => value.slice(0, 19).replace('T', ' ');

export async function request(method, path, headers, body) {
	const options = { method, headers: { ...headers } };
	if (body !== undefined) {
		options.headers['Content-Type'] = 'application/json';
		options.body = JSON.stringify(body);
	}
	try {
		const response = await fetch(path, options);
		const isFile = response.headers.get('Content-Type')?.includes('spreadsheetml');
		const data = isFile ? await response.blob() : parse(await response.text());
		log(method, path, response.status, response.ok, isFile ? `파일 ${data.size}바이트` : data);
		return { ok: response.ok, status: response.status, data };
	}
	catch (error) {
		log(method, path, '응답 없음', false, error.message);
		return { ok: false, status: 0, data: null };
	}
}

export function onSubmit(formId, handler) {
	const form = document.getElementById(formId);
	form.addEventListener('submit', async event => {
		event.preventDefault();
		const button = event.submitter;
		await runOnce(button, () => handler(Object.fromEntries(new FormData(form)), button));
	});
}

export function button(name, handler) {
	const element = document.createElement('button');
	element.type = 'button';
	element.textContent = name;
	element.addEventListener('click', () => runOnce(element, handler));
	return element;
}

export function row(values, buttons) {
	const tr = document.createElement('tr');
	values.forEach(value => tr.insertCell().textContent = value);
	tr.insertCell().append(...buttons);
	return tr;
}

export function setDate(inputId, daysFromToday) {
	const date = new Date();
	date.setDate(date.getDate() + daysFromToday);
	const pad = number => String(number).padStart(2, '0');
	document.getElementById(inputId).value =
		`${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function fill(name, value) {
	document.querySelectorAll(`[data-fill="${name}"]`).forEach(input => input.value = value);
}

async function runOnce(element, handler) {
	element.disabled = true;
	try {
		await handler();
	}
	finally {
		element.disabled = false;
	}
}

function parse(text) {
	try {
		return text ? JSON.parse(text) : null;
	}
	catch {
		return text;
	}
}

function log(method, path, status, ok, data) {
	const item = document.createElement('li');
	item.className = ok ? '' : 'failed';
	const title = document.createElement('strong');
	title.textContent = `${status} ${method} ${path}`;
	item.append(title);
	if (data !== null) {
		const body = document.createElement('pre');
		body.textContent = typeof data === 'string' ? data : JSON.stringify(hideToken(data), null, 2);
		item.append(body);
	}
	document.getElementById('log').prepend(item);
}

function hideToken(data) {
	return data.accessToken ? { ...data, accessToken: '(숨김)' } : data;
}
