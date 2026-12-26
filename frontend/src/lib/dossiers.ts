import type { Dossier, DossierType, FieldSpec, Status } from "./types";
export const types: DossierType[] = ["Certification", "Stage"];
export const statuses: Status[] = [
	"Soumis pour validation",
	"En cours d’examen",
	"À compléter",
	"Validé",
	"Refusé",
];
export const documents: Record<DossierType, [string, string][]> = {
	Certification: [["certificate", "Certificat officiel"]],
	Stage: [
		["attestation", "Attestation de stage"],
		["agreement", "Convention de stage"],
		["report", "Rapport de stage"],
	],
};
export const fields: Record<DossierType, FieldSpec[]> = {
	Certification: [
		["title", "Intitulé de la certification", "text", "Saisir l’intitulé"],
		[
			"organization",
			"Organisme certificateur",
			"text",
			"Saisir le nom de l’organisme",
		],
		["issued", "Date d’obtention", "date"],
		["domain", "Domaine ou spécialité", "text", "Ex. Cybersécurité"],
		["duration", "Durée ou volume horaire", "text", "Ex. 40 heures", true],
		["expires", "Date d’expiration", "date", "", true],
	],
	Stage: [
		[
			"title",
			"Intitulé du stage",
			"text",
			"Ex. Stage en développement web",
		],
		[
			"organization",
			"Organisme d’accueil",
			"text",
			"Saisir le nom de l’organisme",
		],
		["start", "Date de début", "date"],
		["end", "Date de fin", "date"],
		["duration", "Durée totale", "text", "Ex. 8 semaines"],
		[
			"department",
			"Service ou département",
			"text",
			"Ex. Service informatique",
			true,
		],
		[
			"supervisor",
			"Encadrant",
			"text",
			"Saisir le nom de l’encadrant",
			true,
			true,
		],
	],
};
export const demoProfiles = {
	student: { name: "Amel Benali", role: "Espace étudiant", initials: "AB" },
	reviewer: {
		name: "Nadia Mansouri",
		role: "Espace administratif",
		initials: "NM",
	},
};
const fixtures: [number, string, DossierType, string, Status, string][] = [
	[
		104,
		"Stage en développement web",
		"Stage",
		"Amel Benali",
		"En cours d’examen",
		"2026-11-27",
	],
	[
		103,
		"SecNumacadémie",
		"Certification",
		"Amel Benali",
		"Soumis pour validation",
		"2026-11-26",
	],
	[
		102,
		"Stage en systèmes d’information",
		"Stage",
		"Amel Benali",
		"Validé",
		"2026-11-08",
	],
	[
		101,
		"Cisco Networking Essentials",
		"Certification",
		"Amel Benali",
		"Validé",
		"2026-11-03",
	],
	[
		100,
		"Introduction à la cybersécurité",
		"Certification",
		"Amel Benali",
		"Validé",
		"2026-11-02",
	],
	[
		105,
		"Stage en génie logiciel",
		"Stage",
		"Nour Akli",
		"Soumis pour validation",
		"2026-11-28",
	],
];
export const seedDossiers: Dossier[] = fixtures.map(
	([id, title, type, student, status, date]) => ({
		id: "D-" + id,
		title,
		type,
		student,
		status,
		data: { title },
		files: {},
		history: [{ status, date }],
	}),
);
export const isActive = (dossier: Dossier) =>
	!["Brouillon", "Refusé"].includes(dossier.status);
export const occupancy = (dossiers: Dossier[], type: DossierType) =>
	dossiers.filter(
		(d) =>
			d.student === demoProfiles.student.name &&
			d.type === type &&
			isActive(d),
	).length;
export function eligibility(dossiers: Dossier[]) {
	const own = dossiers.filter((d) => d.student === demoProfiles.student.name);
	const approved = own.filter((d) => d.status === "Validé");
	const pending = own.filter((d) =>
		["Soumis pour validation", "En cours d’examen", "À compléter"].includes(
			d.status,
		),
	);
	return {
		approved,
		label:
			approved.length >= 4
				? "Admissible"
				: approved.length + pending.length >= 4
					? "En attente de validation"
					: "Seuil non atteint",
	} as const;
}
