import type { Metadata } from "next";
import { StudentDeposit } from "@/components/student";
export const metadata: Metadata = { title: "Déposer un stage" };
export default async function InternshipPage({
	searchParams,
}: {
	searchParams: Promise<{ dossier?: string }>;
}) {
	return <StudentDeposit type="Stage" id={(await searchParams).dossier} />;
}
