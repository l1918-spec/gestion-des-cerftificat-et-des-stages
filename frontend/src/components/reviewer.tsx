"use client";
import { useEffect, useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { useWorkspace } from "./workspace-context";
import type { Dossier, Status } from "@/lib/types";
import { documents, statuses, types } from "@/lib/dossiers";
import { dateKey, formatDate } from "@/utils/dates";
import { Badge, Button, Card, Field, FormError, Heading, Table } from "./ui";
import { SelectField } from "./pickers";

export function Queue({
	dossiers,
	onReview,
}: {
	dossiers: Dossier[];
	onReview: (id: string) => void;
}) {
	const [query, setQuery] = useState(""),
		[type, setType] = useState("Tous"),
		[status, setStatus] = useState("En attente");
	const rows = dossiers.filter(
		(d) =>
			d.status !== "Brouillon" &&
			(type === "Tous" || type === d.type) &&
			(status === "Tous" ||
				(status === "En attente"
					? statuses.slice(0, 2).includes(d.status)
					: status === d.status)) &&
			(d.title + " " + d.student)
				.toLowerCase()
				.includes(query.trim().toLowerCase()),
	);
	return (
		<>
			<Heading
				title="File d’examen"
				description="Retrouvez les dossiers à traiter."
			/>
			<Card title="Filtres">
				<div className="queue-filters">
					<Field label="Rechercher">
						<input
							type="search"
							placeholder="Étudiant ou dossier"
							value={query}
							onChange={(e) => setQuery(e.target.value)}
						/>
					</Field>
					<SelectField
						label="Type"
						value={type}
						options={["Tous", ...types]}
						onChange={setType}
					/>
					<SelectField
						label="Statut"
						value={status}
						options={["En attente", "Tous", ...statuses]}
						onChange={setStatus}
					/>
				</div>
				<Table
					label="Dossiers à examiner"
					columns={[
						"Dossier",
						"Étudiant",
						"Type",
						"Statut",
						"Action",
					]}
				>
					{rows.length ? (
						rows.map((d) => (
							<tr key={d.id}>
								<td>
									<strong>{d.title}</strong>
								</td>
								<td>{d.student}</td>
								<td>{d.type}</td>
								<td>
									<Badge status={d.status} />
								</td>
								<td>
									<Button
										size="small"
										onClick={() => onReview(d.id)}
									>
										Examiner
									</Button>
								</td>
							</tr>
						))
					) : (
						<tr>
							<td colSpan={5}>
								Aucun dossier ne correspond aux filtres.
							</td>
						</tr>
					)}
				</Table>
			</Card>
		</>
	);
}

function PdfPreview({ file, label }: { file?: File; label: string }) {
	const [url, setUrl] = useState<string | null>(null);
	useEffect(() => {
		if (!(file instanceof File)) return;
		const next = URL.createObjectURL(file);
		setUrl(next);
		return () => URL.revokeObjectURL(next);
	}, [file]);
	return url ? (
		<iframe className="pdf-preview" title={"Aperçu : " + label} src={url} />
	) : (
		<div className="pdf-placeholder">Aperçu PDF · {label}</div>
	);
}

export function Review({
	dossier,
	onDecision,
}: {
	dossier: Dossier;
	onDecision: (dossier: Dossier) => void;
}) {
	const choices = documents[dossier.type];
	const [document, setDocument] = useState(choices[0][0]),
		[reason, setReason] = useState(""),
		[error, setError] = useState("");
	const label =
		choices.find(([key]) => key === document)?.[1] || choices[0][1];
	const pending = statuses.slice(0, 2).includes(dossier.status);
	function decide(event: FormEvent<HTMLFormElement>) {
		event.preventDefault();
		const value = (
			(event.nativeEvent as SubmitEvent)
				.submitter as HTMLButtonElement | null
		)?.value;
		if (value !== "Validé" && value !== "Refusé" && value !== "À compléter")
			return;
		const status: Status = value;
		if (status !== "Validé" && !reason.trim()) {
			setError("Ajoutez un motif pour cette décision.");
			return;
		}
		setError("");
		onDecision({
			...dossier,
			status,
			reason: reason.trim(),
			history: [
				...dossier.history,
				{ status, date: dateKey(new Date()) },
			],
		});
	}
	return (
		<>
			<Heading
				title={dossier.title}
				description={[dossier.student, dossier.type, dossier.id].join(
					" · ",
				)}
			/>
			<Card title="Justificatifs">
				<div
					className="row document-options"
					role="radiogroup"
					aria-label="Justificatif à afficher"
				>
					{choices.map(([key, name]) => (
						<label className="radio" key={key}>
							<input
								type="radio"
								name="document"
								checked={key === document}
								onChange={() => setDocument(key)}
							/>
							<span className="radio-mark" aria-hidden />
							{name}
						</label>
					))}
				</div>
				<PdfPreview
					key={document}
					file={dossier.files[document]}
					label={label}
				/>
			</Card>
			<div className="columns">
				<Card title="Décision">
					{pending ? (
						<form noValidate className="stack" onSubmit={decide}>
							<Field label="Motif de la décision" optional>
								<textarea
									aria-invalid={!!error || undefined}
									aria-describedby={
										error ? "reason-error" : undefined
									}
									rows={3}
									placeholder="Indiquer le motif de la décision"
									value={reason}
									onChange={(e) => {
										setReason(e.target.value);
										setError("");
									}}
								/>
							</Field>
							<FormError id="reason-error">{error}</FormError>
							<div className="row between decision-actions">
								<Button
									variant="danger"
									type="submit"
									value="Refusé"
								>
									Refuser
								</Button>
								<div className="row">
									<Button
										variant="secondary"
										type="submit"
										value="À compléter"
									>
										Demander une correction
									</Button>
									<Button type="submit" value="Validé">
										Valider
									</Button>
								</div>
							</div>
						</form>
					) : (
						<>
							<Badge status={dossier.status} />
							{dossier.reason && <p>{dossier.reason}</p>}
						</>
					)}
				</Card>
				<Card title="Historique">
					{dossier.history
						.slice()
						.reverse()
						.map(({ status, date }, i) => (
							<div className="row between" key={i}>
								<span>{status}</span>
								<time className="muted" dateTime={date}>
									{formatDate(date)}
								</time>
							</div>
						))}
				</Card>
			</div>
		</>
	);
}

export function AdministrativeQueue() {
	const { dossiers } = useWorkspace(),
		router = useRouter();
	return (
		<Queue
			dossiers={dossiers}
			onReview={(id) =>
				router.push(
					"/administration/dossiers/" + encodeURIComponent(id),
				)
			}
		/>
	);
}
export function AdministrativeReview({ id }: { id: string }) {
	const { dossiers, write } = useWorkspace();
	const dossier = dossiers.find(
		(d) => d.id === id && d.status !== "Brouillon",
	);
	return dossier ? (
		<Review key={id} dossier={dossier} onDecision={write} />
	) : (
		<Card title="Dossier indisponible">
			<Link href="/administration">Ouvrir la file d’examen</Link>
		</Card>
	);
}
