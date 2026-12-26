import type { ButtonHTMLAttributes, ReactNode } from "react";
import {
	CircleCheck,
	CircleX,
	Clock3,
	FileText,
	TriangleAlert,
	Upload,
} from "lucide-react";
const badges = {
	Brouillon: ["draft", FileText],
	"Soumis pour validation": ["review", Upload],
	"En cours d’examen": ["review", Clock3],
	"À compléter": ["warning", TriangleAlert],
	"En attente de validation": ["warning", Clock3],
	Validé: ["success", CircleCheck],
	Admissible: ["success", CircleCheck],
	Refusé: ["error", CircleX],
	"Seuil non atteint": ["draft", FileText],
} as const;
export function Button({
	variant = "primary",
	size = "medium",
	className = "",
	children,
	...props
}: ButtonHTMLAttributes<HTMLButtonElement> & {
	variant?: "primary" | "secondary" | "outlined" | "navy" | "danger";
	size?: "small" | "medium" | "large";
}) {
	return (
		<button className={`button ${variant} ${size} ${className}`} {...props}>
			{children}
		</button>
	);
}
export function Badge({ status }: { status: keyof typeof badges }) {
	const [tone, Icon] = badges[status] || badges.Brouillon;
	return (
		<span className={"badge " + tone}>
			<Icon size={14} aria-hidden />
			{status}
		</span>
	);
}
export function Card({
	title,
	children,
	className = "",
}: {
	title: string;
	children: ReactNode;
	className?: string;
}) {
	return (
		<section className={"card stack " + className}>
			<h2>{title}</h2>
			{children}
		</section>
	);
}
export function Heading({
	title,
	description,
	action,
}: {
	title: string;
	description?: string;
	action?: ReactNode;
}) {
	return (
		<div className="row between page-heading">
			<div>
				<h1>{title}</h1>
				{description && <p className="muted">{description}</p>}
			</div>
			{action}
		</div>
	);
}
export function FieldLabel({
	children,
	optional = false,
}: {
	children: ReactNode;
	optional?: boolean;
}) {
	return (
		<span>
			{children}
			{optional && (
				<>
					{" "}
					<span className="optional">(facultatif)</span>
				</>
			)}
		</span>
	);
}
export function Field({
	label,
	optional,
	wide = false,
	children,
}: {
	label: string;
	optional?: boolean;
	wide?: boolean;
	children: ReactNode;
}) {
	return (
		<label className={"field" + (wide ? " wide" : "")}>
			<FieldLabel optional={optional}>{label}</FieldLabel>
			{children}
		</label>
	);
}
export function Table({
	label,
	columns,
	children,
}: {
	label: string;
	columns: string[];
	children: ReactNode;
}) {
	return (
		<div className="table-scroll" tabIndex={0} aria-label={label}>
			<table>
				<thead>
					<tr>
						{columns.map((c) => (
							<th key={c} scope="col">
								{c}
							</th>
						))}
					</tr>
				</thead>
				<tbody>{children}</tbody>
			</table>
		</div>
	);
}
export function Meter({
	label,
	value,
	max = 3,
	secondary = false,
}: {
	label: string;
	value: number;
	max?: number;
	secondary?: boolean;
}) {
	return (
		<div
			className={"meter" + (secondary ? " secondary-meter" : "")}
			role="meter"
			aria-label={label}
			aria-valuenow={Math.min(value, max)}
			aria-valuemin={0}
			aria-valuemax={max}
		>
			{Array.from({ length: max }, (_, i) => (
				<span className={i < value ? "used" : ""} key={i} />
			))}
		</div>
	);
}

export function FormError({
	id,
	children,
}: {
	id?: string;
	children: ReactNode;
}) {
	if (!children) return null;
	return (
		<span id={id} role="alert" className="error-text form-error">
			<CircleX size={16} aria-hidden="true" />
			{children}
		</span>
	);
}
