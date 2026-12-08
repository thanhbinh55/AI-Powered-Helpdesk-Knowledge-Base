const time = new Intl.DateTimeFormat('vi-VN', { hour: '2-digit', minute: '2-digit' });
const date = new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' });

export const formatClock = (value: string) => time.format(new Date(value));

/** "Hôm nay", "Hôm qua" or the date, in the reader's time zone. */
export function formatDay(value: string, now = new Date()) {
  const day = date.format(new Date(value));
  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);
  return day === date.format(now) ? 'Hôm nay' : day === date.format(yesterday) ? 'Hôm qua' : day;
}

export const formatTime = (value: string) => `${formatDay(value)}, ${formatClock(value)}`;
