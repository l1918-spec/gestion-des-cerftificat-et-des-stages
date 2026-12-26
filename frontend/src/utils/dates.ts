const pad = (n: number) => String(n).padStart(2, "0");
export const dateKey = (date: Date) =>
	[date.getFullYear(), pad(date.getMonth() + 1), pad(date.getDate())].join(
		"-",
	);
export const fromKey = (value: string) => new Date(value + "T12:00:00");
export const formatDate = (value: string) =>
	new Intl.DateTimeFormat("fr-FR", { dateStyle: "long" }).format(
		fromKey(value),
	);
export const displayDate = (value?: string) =>
	value ? value.split("-").reverse().join("/") : "JJ/MM/AAAA";
