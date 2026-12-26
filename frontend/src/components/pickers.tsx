"use client";
import {
	useEffect,
	useId,
	useRef,
	useState,
	type ReactNode,
	type KeyboardEvent,
} from "react";
import {
	CalendarDays,
	ChevronDown,
	ChevronLeft,
	ChevronRight,
	type LucideIcon,
} from "lucide-react";
import { dateKey, displayDate, fromKey } from "@/utils/dates";
import { Button, FieldLabel, FormError } from "./ui";

function Picker({
	label,
	optional,
	error,
	popup,
	display,
	empty,
	icon: Icon,
	children,
}: {
	label: string;
	optional?: boolean;
	error?: string;
	popup: "listbox" | "dialog";
	display: string;
	empty?: boolean;
	icon: LucideIcon;
	children: (close: (restore?: boolean) => void) => ReactNode;
}) {
	const id = useId(),
		root = useRef<HTMLDivElement>(null),
		trigger = useRef<HTMLButtonElement>(null),
		panel = useRef<HTMLDivElement>(null);
	const [open, setOpen] = useState(false);
	function close(restore = false) {
		setOpen(false);
		if (restore) trigger.current?.focus();
	}
	useEffect(() => {
		if (!open) return;
		const outside = (e: PointerEvent) => {
			if (e.target instanceof Node && !root.current?.contains(e.target))
				close();
		};
		document.addEventListener("pointerdown", outside);
		return () => document.removeEventListener("pointerdown", outside);
	}, [open]);
	useEffect(() => {
		if (open)
			panel.current
				?.querySelector<HTMLElement>("[data-initial]")
				?.focus();
	}, [open]);
	return (
		<div
			ref={root}
			className="field picker"
			onBlur={(e) => {
				if (!e.currentTarget.contains(e.relatedTarget)) close();
			}}
			onKeyDown={(e) => {
				if (e.key === "Escape" && open) {
					e.preventDefault();
					close(true);
				}
			}}
		>
			<span id={id + "-label"}>
				<FieldLabel optional={optional}>{label}</FieldLabel>
			</span>
			<button
				ref={trigger}
				type="button"
				className="input picker-trigger"
				aria-haspopup={popup}
				aria-expanded={open}
				aria-controls={open ? id + "-panel" : undefined}
				aria-labelledby={id + "-label " + id + "-value"}
				aria-invalid={!!error || undefined}
				aria-describedby={error ? id + "-error" : undefined}
				onClick={() => setOpen(!open)}
				onKeyDown={(e) => {
					if (["ArrowDown", "ArrowUp"].includes(e.key)) {
						e.preventDefault();
						setOpen(true);
					}
				}}
			>
				<span
					id={id + "-value"}
					className={empty ? "input-placeholder" : undefined}
				>
					{display}
				</span>
				<Icon size={18} aria-hidden />
			</button>
			<FormError id={id + "-error"}>{error}</FormError>
			{open && (
				<div
					ref={panel}
					id={id + "-panel"}
					role={popup}
					aria-labelledby={id + "-label"}
					className="picker-panel"
				>
					{children(close)}
				</div>
			)}
		</div>
	);
}
export function SelectField({
	label,
	value,
	options,
	onChange,
}: {
	label: string;
	value: string;
	options: readonly string[];
	onChange: (value: string) => void;
}) {
	return (
		<Picker
			label={label}
			popup="listbox"
			icon={ChevronDown}
			display={value}
		>
			{(close) => (
				<div
					className="options"
					onKeyDown={(e) => {
						const buttons = [
								...e.currentTarget.querySelectorAll("button"),
							],
							i = buttons.findIndex(
								(button) => button === document.activeElement,
							);
						const indices: Record<string, number> = {
							ArrowDown: (i + 1) % buttons.length,
							ArrowUp: (i + buttons.length - 1) % buttons.length,
							Home: 0,
							End: buttons.length - 1,
						};
						const next = indices[e.key];
						if (next !== undefined) {
							e.preventDefault();
							buttons[next].focus();
						}
					}}
				>
					{options.map((item) => (
						<button
							type="button"
							role="option"
							aria-selected={item === value}
							data-initial={item === value ? true : undefined}
							tabIndex={-1}
							key={item}
							onClick={() => {
								onChange(item);
								close(true);
							}}
						>
							{item}
						</button>
					))}
				</div>
			)}
		</Picker>
	);
}
const months = new Intl.DateTimeFormat("fr-FR", {
	month: "long",
	year: "numeric",
});
const dates = new Intl.DateTimeFormat("fr-FR", { dateStyle: "full" });
export function DateField({
	label,
	value,
	optional,
	error,
	onChange,
}: {
	label: string;
	value?: string;
	optional?: boolean;
	error?: string;
	onChange: (value: string) => void;
}) {
	const [cursor, setCursor] = useState<Date | null>(null);
	const current = cursor || (value ? fromKey(value) : new Date());
	const year = current.getFullYear(),
		month = current.getMonth();
	const start = (new Date(year, month, 1).getDay() + 6) % 7,
		count = new Date(year, month + 1, 0).getDate();
	function moveMonth(step: number) {
		const target = new Date(year, month + step, 1, 12);
		target.setDate(
			Math.min(
				current.getDate(),
				new Date(
					target.getFullYear(),
					target.getMonth() + 1,
					0,
				).getDate(),
			),
		);
		setCursor(target);
		return target;
	}
	function keyNav(event: KeyboardEvent<HTMLButtonElement>) {
		const offsets: Record<string, number> = {
			ArrowLeft: -1,
			ArrowRight: 1,
			ArrowUp: -7,
			ArrowDown: 7,
		};
		const days = offsets[event.key];
		if (days === undefined && !["PageUp", "PageDown"].includes(event.key))
			return;
		event.preventDefault();
		const calendar = event.currentTarget.closest(".calendar");
		let next: Date;
		if (days !== undefined) {
			next = fromKey(
				event.currentTarget.dataset.date || dateKey(current),
			);
			next.setDate(next.getDate() + days);
			setCursor(next);
		} else next = moveMonth(event.key === "PageUp" ? -1 : 1);
		requestAnimationFrame(() =>
			calendar
				?.querySelector<HTMLElement>(
					'[data-date="' + dateKey(next) + '"]',
				)
				?.focus(),
		);
	}
	return (
		<Picker
			label={label}
			optional={optional}
			error={error}
			popup="dialog"
			icon={CalendarDays}
			empty={!value}
			display={displayDate(value)}
		>
			{(close) => {
				const commit = (next: string) => {
					onChange(next);
					setCursor(next ? fromKey(next) : null);
					close(true);
				};
				return (
					<div className="calendar">
						<div className="row between">
							<button
								type="button"
								aria-label="Mois précédent"
								onClick={() => moveMonth(-1)}
							>
								<ChevronLeft size={18} />
							</button>
							<strong aria-live="polite">
								{months.format(current)}
							</strong>
							<button
								type="button"
								aria-label="Mois suivant"
								onClick={() => moveMonth(1)}
							>
								<ChevronRight size={18} />
							</button>
						</div>
						<div className="calendar-days">
							{[
								"Lun",
								"Mar",
								"Mer",
								"Jeu",
								"Ven",
								"Sam",
								"Dim",
							].map((d) => (
								<small key={d}>{d}</small>
							))}
							{Array.from({ length: start }, (_, i) => (
								<span key={"empty" + i} />
							))}
							{Array.from({ length: count }, (_, i) => {
								const day = new Date(year, month, i + 1, 12),
									key = dateKey(day),
									active =
										day.getDate() === current.getDate();
								return (
									<button
										key={key}
										type="button"
										data-date={key}
										data-initial={active ? true : undefined}
										tabIndex={active ? 0 : -1}
										aria-label={dates.format(day)}
										aria-pressed={key === value}
										onKeyDown={keyNav}
										onClick={() => commit(key)}
									>
										{i + 1}
									</button>
								);
							})}
						</div>
						<div className="row between">
							<Button
								type="button"
								size="small"
								variant="secondary"
								onClick={() => commit(dateKey(new Date()))}
							>
								Aujourd’hui
							</Button>
							{optional && (
								<Button
									type="button"
									size="small"
									variant="outlined"
									onClick={() => commit("")}
								>
									Effacer
								</Button>
							)}
						</div>
					</div>
				);
			}}
		</Picker>
	);
}
