import { button, dateTime, fill, onSubmit, request, row, setDate, statusName, won } from './common.js';

const KEY = 'apiKey';
const NUMBERS = 'bookingNumbers';
const bookings = new Map();

const call = (method, path, body) => request(method, path, { 'X-API-Key': sessionStorage.getItem(KEY) ?? '' }, body);
const pathOf = bookingNumber => `/api/bookings/${encodeURIComponent(bookingNumber)}`;
const savedNumbers = () => JSON.parse(localStorage.getItem(NUMBERS) ?? '[]');

function saveNumbers(numbers) {
	localStorage.setItem(NUMBERS, JSON.stringify(numbers));
}

async function load(bookingNumber) {
	const { ok, data } = await call('GET', pathOf(bookingNumber));
	if (ok) {
		bookings.set(bookingNumber, data);
	}
	else {
		bookings.delete(bookingNumber);
	}
	render();
	return ok;
}

async function change(bookingNumber, action) {
	await call('POST', `${pathOf(bookingNumber)}/${action}`);
	await load(bookingNumber);
}

async function add(bookingNumber) {
	if (await load(bookingNumber)) {
		saveNumbers([bookingNumber, ...savedNumbers().filter(number => number !== bookingNumber)]);
		render();
	}
}

async function refresh() {
	for (const bookingNumber of savedNumbers()) {
		await load(bookingNumber);
	}
}

function remove(bookingNumber) {
	saveNumbers(savedNumbers().filter(number => number !== bookingNumber));
	render();
}

function render() {
	document.getElementById('bookings').replaceChildren(...savedNumbers().map(toRow));
}

function toRow(bookingNumber) {
	const booking = bookings.get(bookingNumber);
	const values = booking
		? [statusName(booking.status), booking.roomTypeId, booking.guestName, booking.checkIn, booking.checkOut,
			won(booking.amount), dateTime(booking.expiresAt)]
		: ['조회 안 됨', '', '', '', '', '', ''];
	return row([bookingNumber, ...values], [
		button('결제', () => change(bookingNumber, 'payments')),
		button('취소', () => change(bookingNumber, 'cancel')),
		button('새로고침', () => load(bookingNumber)),
		button('빼기', () => remove(bookingNumber))
	]);
}

function showKeyState() {
	document.getElementById('key-state').textContent = sessionStorage.getItem(KEY) ? '적용됨' : '입력 필요';
}

onSubmit('key-form', async ({ apiKey }) => {
	sessionStorage.setItem(KEY, apiKey);
	document.getElementById('api-key').value = '';
	showKeyState();
	await refresh();
});

onSubmit('booking-form', async form => {
	const { ok, data } = await call('POST', '/api/bookings', { ...form, roomTypeId: Number(form.roomTypeId) });
	if (ok) {
		await add(data.bookingNumber);
	}
});

onSubmit('find-form', ({ bookingNumber }) => add(bookingNumber.trim()));
document.getElementById('refresh').addEventListener('click', refresh);

setDate('check-in', 0);
setDate('check-out', 1);
fill('roomTypeId', localStorage.getItem('roomTypeId') ?? '');
showKeyState();
render();
if (sessionStorage.getItem(KEY)) {
	refresh();
}
