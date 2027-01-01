import { button, createSession, dateTime, onSubmit, row, setDate, statusName, won } from './common.js';

const session = createSession('customer', '/api/login', clear);
let period = null;

function clear() {
	period = null;
	document.getElementById('rooms').replaceChildren();
	document.getElementById('bookings').replaceChildren();
}

async function findRooms() {
	const { ok, data } = await session.call('GET', `/api/room-types?${new URLSearchParams(period)}`);
	const rooms = ok ? data : [];
	document.getElementById('rooms').replaceChildren(...rooms.map(toRoomRow));
	if (ok) {
		document.getElementById('room-state').textContent =
			`${period.checkIn} ~ ${period.checkOut}: 예약 가능한 객실 ${rooms.length}개 (최대 100개까지 표시)`;
	}
}

async function findBookings() {
	const { ok, data } = await session.call('GET', '/api/bookings');
	if (ok) {
		document.getElementById('bookings').replaceChildren(...data.map(toBookingRow));
	}
}

async function refresh() {
	if (period) {
		await findRooms();
	}
	await findBookings();
}

async function book(roomTypeId) {
	const guestName = document.getElementById('guest-name').value;
	await session.call('POST', '/api/bookings', { roomTypeId, guestName, ...period });
	await refresh();
}

async function change(bookingNumber, action) {
	await session.call('POST', `/api/bookings/${encodeURIComponent(bookingNumber)}/${action}`);
	await refresh();
}

function toRoomRow(room) {
	return row([room.propertyName, room.roomTypeName, won(room.price), room.remainingQuantity],
		[button('예약', () => book(room.roomTypeId))]);
}

function toBookingRow(booking) {
	return row([booking.bookingNumber, statusName(booking.status), booking.propertyName, booking.roomTypeName,
		booking.guestName, booking.checkIn, booking.checkOut, won(booking.amount), dateTime(booking.expiresAt)], [
		button('결제', () => change(booking.bookingNumber, 'payments')),
		button('취소', () => change(booking.bookingNumber, 'cancel'))
	]);
}

onSubmit('login-form', async form => {
	if (await session.login(form)) {
		await findBookings();
	}
});

onSubmit('room-form', ({ checkIn, checkOut }) => {
	period = { checkIn, checkOut };
	return findRooms();
});

document.getElementById('refresh').addEventListener('click', refresh);

setDate('check-in', 0);
setDate('check-out', 1);
if (session.isLoggedIn()) {
	findBookings();
}
