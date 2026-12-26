"use client";
import { useEffect, useRef, useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { useWorkspace } from "./workspace-context";
import type { Dossier, DossierType, StudentScreen, Status } from "@/lib/types";
import { Upload } from "lucide-react";
import {
	demoProfiles,
	documents,
	eligibility,
	fields,
	isActive,
	occupancy,
	types,
} from "@/lib/dossiers";
import { dateKey, formatDate } from "@/utils/dates";
import {
	Badge,
	Button,
	Card,
	Field,
	FormError,
	Heading,
	Meter,
	Table,
} from "./ui";
import { DateField } from "./pickers";

export function Dashboard({
	dossiers,
	navigate,
}: {
	dossiers: Dossier[];
	navigate: (next: StudentScreen, id?: string) => void;
}) {
	const own = dossiers.filter((d) => d.student === demoProfiles.student.name);
	const { approved, label } = eligibility(dossiers);
	const internships = approved.filter((d) => d.type === "Stage").length;
	return (
		<>
			<Heading
				title="Vue d’ensemble"
				description="Consultez vos dossiers et votre admissibilité au master."
				action={
					<Button onClick={() => navigate("internship")}>
						Déposer un stage
					</Button>
				}
			/>
			<div className="columns">
				<Card title="Admissibilité au master">
					<div className="row between">
						<p className="metric">{approved.length} / 4</p>
						<Badge status={label} />
					</div>
					<Meter
						label="Dossiers validés"
						value={approved.length}
						max={4}
					/>
					<p>
						{approved.length - internships} certifications validées
						· {internships}{" "}
						{internships === 1 ? "stage validé" : "stages validés"}
					</p>
				</Card>
				<Card title="Places de dépôt">
					{types.map((type) => {
						const used = occupancy(dossiers, type);
						return (
							<div className="tight" key={type}>
								<div className="row between">
									<strong>
										{type === "Stage"
											? "Stages"
											: "Certifications"}
									</strong>
									<span>{used} / 3</span>
								</div>
								<Meter
									label={type + " · places occupées"}
									value={used}
									secondary
								/>
							</div>
						);
					})}
				</Card>
			</div>
			<Card title="Mes dossiers">
				<Table
					label="Mes dossiers"
					columns={[
						"Dossier",
						"Type",
						"Statut",
						"Dernière activité",
						"Action",
					]}
				>
					{own.map((d) => (
						<tr key={d.id}>
							<td>
								<strong>{d.title}</strong>
							</td>
							<td>{d.type}</td>
							<td>
								<Badge status={d.status} />
							</td>
							<td>
								{d.history.length
									? formatDate(
											d.history[d.history.length - 1]
												.date,
										)
									: "—"}
							</td>
							<td>
								{["Brouillon", "À compléter"].includes(
									d.status,
								) ? (
									<Button
										variant="outlined"
										size="small"
										onClick={() =>
											navigate(
												d.type === "Stage"
													? "internship"
													: "certification",
												d.id,
											)
										}
									>
										{d.status === "Brouillon"
											? "Reprendre"
											: "Corriger"}
									</Button>
								) : null}
							</td>
						</tr>
					))}
				</Table>
			</Card>
		</>
	);
}

function UploadField({
	label,
	file,
	error,
	onChange,
}: {
	label: string;
	error?: string;
	file?: File;
	onChange: (file: File) => void;
}) {
	return (
		<Field label={label}>
			<span className="file-picker">
				<input
					aria-invalid={!!error || undefined}
					aria-describedby={error ? "deposit-error" : undefined}
					type="file"
					accept="application/pdf,.pdf"
					onChange={(e) => {
						if (e.target.files?.[0]) onChange(e.target.files[0]);
					}}
				/>
				<span className="file-copy">
					<span aria-live="polite">
						{file?.name || "Aucun fichier sélectionné"}
					</span>
					<small>Format PDF</small>
				</span>
				<span
					className="button outlined medium upload-action"
					aria-hidden
				>
					<Upload size={18} />
					Choisir un fichier
				</span>
			</span>
			{error && <FormError id="deposit-error">{error}</FormError>}
		</Field>
	);
}

export function Deposit({
	type,
	dossiers,
	existing,
	onSave,
}: {
	type: DossierType;
	dossiers: Dossier[];
	existing?: Dossier;
	onSave: (dossier: Dossier) => void;
}) {
	const [values, setValues] = useState<Record<string, string>>(
			existing?.data || {},
		),
		[files, setFiles] = useState<Record<string, File>>(
			existing?.files || {},
		),
		[error, setError] = useState(""),
		[invalid, setInvalid] = useState("");
	const formRef = useRef<HTMLFormElement>(null);
	useEffect(() => {
		if (invalid)
			formRef.current
				?.querySelector<HTMLElement>('[aria-invalid="true"]')
				?.focus();
	}, [invalid]);
	const stage = type === "Stage";
	function submit(event: FormEvent<HTMLFormElement>) {
		event.preventDefault();
		const draft =
			(
				(event.nativeEvent as SubmitEvent)
					.submitter as HTMLButtonElement | null
			)?.value === "draft";
		setInvalid("");
		setError("");
		if (!draft) {
			const missing = fields[type].find(
				([key, , , , optional]) => !optional && !values[key]?.trim(),
			);
			if (missing) {
				setInvalid(missing[0]);
				setError("Renseignez le champ : " + missing[1] + ".");
				return;
			}
			if (stage && values.end < values.start) {
				setInvalid("end");
				setError(
					"La date de fin doit être postérieure ou égale à la date de début.",
				);
				return;
			}
			if (
				existing?.status !== "À compléter" &&
				occupancy(dossiers, type) >= 3
			) {
				setError("Le quota de trois dossiers actifs est atteint.");
				return;
			}
			if (
				dossiers.some(
					(d) =>
						d.id !== existing?.id &&
						d.student === demoProfiles.student.name &&
						d.type === type &&
						isActive(d) &&
						d.title.toLowerCase() ===
							values.title.trim().toLowerCase(),
				)
			) {
				setError("Un dossier actif porte déjà cet intitulé.");
				return;
			}
		}
		for (const [key, label] of documents[type]) {
			const file = files[key];
			if (
				file instanceof File &&
				!file.name.toLowerCase().endsWith(".pdf") &&
				file.type !== "application/pdf"
			) {
				setInvalid(key);
				setError(label + " : choisissez un document PDF.");
				return;
			}
			if (!draft && !file) {
				setInvalid(key);
				setError("Ajoutez le justificatif : " + label + ".");
				return;
			}
		}
		const status: Status = draft ? "Brouillon" : "Soumis pour validation";
		onSave({
			id: existing?.id || "D-" + crypto.randomUUID().slice(0, 8),
			title: values.title?.trim() || "Brouillon sans intitulé",
			student: demoProfiles.student.name,
			type,
			status,
			data: values,
			files,
			history: [
				...(existing?.history || []),
				{ status, date: dateKey(new Date()) },
			],
		});
	}
	return (
		<>
			<Heading
				title={
					existing?.status === "À compléter"
						? "Corriger le dossier"
						: stage
							? "Déposer un stage"
							: "Déposer une certification"
				}
				description="Les champs sont obligatoires sauf mention contraire."
			/>
			<form
				ref={formRef}
				noValidate
				className="stack form-layout"
				onSubmit={submit}
			>
				{existing?.reason && (
					<Card title="Motif de correction">
						<p>{existing.reason}</p>
					</Card>
				)}
				<Card title="Informations du dossier">
					<div className="fields">
						{fields[type].map(
							([
								key,
								label,
								kind,
								placeholder,
								optional,
								wide,
							]) => {
								const change = (value: string) => {
									setValues((previous) => ({
										...previous,
										[key]: value,
									}));
									if (invalid === key) {
										setInvalid("");
										setError("");
									}
								};
								return kind === "date" ? (
									<DateField
										key={key}
										label={label}
										optional={optional}
										error={
											invalid === key ? error : undefined
										}
										value={values[key]}
										onChange={change}
									/>
								) : (
									<Field
										key={key}
										label={label}
										optional={optional}
										wide={wide}
									>
										<input
											value={values[key] || ""}
											placeholder={placeholder}
											required={!optional}
											aria-invalid={
												invalid === key || undefined
											}
											aria-describedby={
												invalid === key
													? "deposit-error"
													: undefined
											}
											onChange={(e) =>
												change(e.target.value)
											}
										/>
										{invalid === key && (
											<FormError id="deposit-error">
												{error}
											</FormError>
										)}
									</Field>
								);
							},
						)}
					</div>
				</Card>
				<Card title="Justificatifs PDF">
					<div
						className={
							"upload-grid" + (stage ? " internship-uploads" : "")
						}
					>
						{documents[type].map(([key, label]) => (
							<UploadField
								key={key}
								label={label}
								file={files[key]}
								error={invalid === key ? error : undefined}
								onChange={(file) => {
									setFiles((previous) => ({
										...previous,
										[key]: file,
									}));
									if (invalid === key) {
										setInvalid("");
										setError("");
									}
								}}
							/>
						))}
					</div>
				</Card>
				{!invalid && <FormError>{error}</FormError>}
				<div className="deposit-actions">
					{existing?.status !== "À compléter" && (
						<Button
							variant="secondary"
							type="submit"
							value="draft"
							formNoValidate
						>
							Enregistrer le brouillon
						</Button>
					)}
					<Button type="submit" value="submit">
						Soumettre le dossier
					</Button>
				</div>
			</form>
		</>
	);
}

export function StudentDashboard() {
	const { dossiers } = useWorkspace(),
		router = useRouter();
	return (
		<Dashboard
			dossiers={dossiers}
			navigate={(screen, id) => {
				const href =
					screen === "certification"
						? "/etudiant/certifications/nouveau"
						: screen === "internship"
							? "/etudiant/stages/nouveau"
							: "/etudiant";
				router.push(
					href + (id ? "?dossier=" + encodeURIComponent(id) : ""),
				);
			}}
		/>
	);
}
export function StudentDeposit({
	type,
	id,
}: {
	type: DossierType;
	id?: string;
}) {
	const { dossiers, write } = useWorkspace(),
		router = useRouter();
	const existing = dossiers.find(
		(d) =>
			d.id === id &&
			d.type === type &&
			d.student === demoProfiles.student.name &&
			["Brouillon", "À compléter"].includes(d.status),
	);
	return (
		<Deposit
			key={type + id}
			type={type}
			dossiers={dossiers}
			existing={existing}
			onSave={(dossier) => {
				write(dossier);
				router.push("/etudiant");
			}}
		/>
	);
}
