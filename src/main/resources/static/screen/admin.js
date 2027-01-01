import { button, dateTime, fill, onSubmit, request, row, setDate, statusName, won } from './common.js';

const TOKEN = 'accessToken';
const LOGIN_ID = 'loginId';
let condition = {};
let page = 1;

const call = (method, path, body) => {
	const token = sessionStorage.getItem(TOKEN);
	return request(method, path, token ? { Authorization: `Bearer ${token}` } : {}, body);
};

function remember(name, value) {
	localStorage.setItem(name, value);
	fill(name, value);
}

function showLoginState() {
	const loginId = sessionStorage.getItem(LOGIN_ID);
	document.getElementById('login-state').textContent = loginId ? `${loginId} 로그인 중 (30분 뒤 만료)` : '로그인 필요';
}

function logout() {
	sessionStorage.removeItem(TOKEN);
	sessionStorage.removeItem(LOGIN_ID);
	clearResult();
	showLoginState();
}

function clearResult() {
	document.getElementById('bookings').replaceChildren();
	document.getElementById('page-state').textContent = '';
	document.getElementById('previous').disabled = true;
	document.getElementById('next').disabled = true;
}

function query(extra) {
	const filled = Object.entries({ ...condition, ...extra }).filter(([, value]) => value !== '');
	return new URLSearchParams(filled).toString();
}

async function search() {
	document.getElementById('previous').disabled = true;
	document.getElementById('next').disabled = true;
	const { ok, data } = await call('GET', `/admin/bookings?${query({ page })}`);
	if (!ok) {
		clearResult();
		return;
	}
	const lastPage = Math.max(1, Math.ceil(data.totalCount / data.size));
	document.getElementById('bookings').replaceChildren(...data.items.map(toRow));
	document.getElementById('page-state').textContent = `${page} / ${lastPage}쪽, 전체 ${data.totalCount}건`;
	document.getElementById('previous').disabled = page <= 1;
	document.getElementById('next').disabled = page >= lastPage;
}

function toRow(booking) {
	return row([booking.bookingNumber, statusName(booking.status), `${booking.propertyName} (${booking.propertyId})`,
		`${booking.roomTypeName} (${booking.roomTypeId})`, booking.guestName, booking.checkIn, booking.checkOut,
		won(booking.amount), dateTime(booking.createdAt)], [
		button('취소', async () => {
			await call('POST', `/admin/bookings/${encodeURIComponent(booking.bookingNumber)}/cancel`);
			await search();
		})
	]);
}

async function download() {
	const { ok, data } = await call('GET', `/admin/bookings/download?${query()}`);
	if (!ok) {
		return;
	}
	const link = document.createElement('a');
	link.href = URL.createObjectURL(data);
	link.download = 'bookings.xlsx';
	link.click();
	setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}

onSubmit('login-form', async ({ loginId, password }) => {
	logout();
	const { ok, data } = await request('POST', '/admin/login', {}, { loginId, password });
	if (ok) {
		sessionStorage.setItem(TOKEN, data.accessToken);
		sessionStorage.setItem(LOGIN_ID, loginId);
		document.getElementById('password').value = '';
	}
	showLoginState();
});

onSubmit('property-create-form', async ({ name }) => {
	const { ok, data } = await call('POST', '/admin/properties', { name });
	if (ok) {
		remember('propertyId', data.id);
	}
});

onSubmit('property-update-form', ({ id, name }) => call('PUT', `/admin/properties/${id}`, { name }));

onSubmit('manager-form', ({ propertyId, loginId, password }) =>
	call('POST', '/admin/property-managers', { propertyId: Number(propertyId), loginId, password }));

onSubmit('room-type-create-form', async ({ propertyId, name, price }) => {
	const { ok, data } = await call('POST', `/admin/properties/${propertyId}/room-types`, { name, price: Number(price) });
	if (ok) {
		remember('roomTypeId', data.id);
	}
});

onSubmit('room-type-update-form', ({ id, name, price }) =>
	call('PUT', `/admin/room-types/${id}`, { name, price: Number(price) }));

onSubmit('stock-form', ({ roomTypeId, startDate, endDate, totalQuantity }) =>
	call('PUT', `/admin/room-types/${roomTypeId}/stocks`,
		{ startDate, endDate, totalQuantity: Number(totalQuantity) }));

onSubmit('search-form', (form, submitter) => {
	condition = form;
	page = 1;
	return submitter.value === 'download' ? download() : search();
});

document.getElementById('logout').addEventListener('click', logout);
document.getElementById('previous').addEventListener('click', () => {
	page--;
	search();
});
document.getElementById('next').addEventListener('click', () => {
	page++;
	search();
});

setDate('stock-start', 0);
setDate('stock-end', 30);
fill('propertyId', localStorage.getItem('propertyId') ?? '');
fill('roomTypeId', localStorage.getItem('roomTypeId') ?? '');
showLoginState();
