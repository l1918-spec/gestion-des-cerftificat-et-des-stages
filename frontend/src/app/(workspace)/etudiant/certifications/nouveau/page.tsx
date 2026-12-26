import type { Metadata } from "next";
import { StudentDeposit } from "@/components/student";
export const metadata: Metadata = { title: "Déposer une certification" };
export default async function CertificationPage({
	searchParams,
}: {
	searchParams: Promise<{ dossier?: string }>;
}) {
	return (
		<StudentDeposit
			type="Certification"
			id={(await searchParams).dossier}
		/>
	);
}
