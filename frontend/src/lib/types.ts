export type Role = "student" | "reviewer";
export type DossierType = "Certification" | "Stage";
export type Status =
	| "Brouillon"
	| "Soumis pour validation"
	| "En cours d’examen"
	| "À compléter"
	| "Validé"
	| "Refusé";
export type HistoryEntry = { status: Status; date: string };
export type Dossier = {
	id: string;
	title: string;
	type: DossierType;
	student: string;
	status: Status;
	reason?: string;
	data: Record<string, string>;
	files: Record<string, File>;
	history: HistoryEntry[];
};
export type FieldSpec = [
	key: string,
	label: string,
	kind: "text" | "date",
	placeholder?: string,
	optional?: boolean,
	wide?: boolean,
];
export type StudentScreen = "dashboard" | "certification" | "internship";
