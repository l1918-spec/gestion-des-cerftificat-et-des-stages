import type { Metadata } from "next";
import { AdministrativeReview } from "@/components/reviewer";
export const metadata: Metadata = { title: "Examen du dossier" };
export default async function ReviewPage({
	params,
}: {
	params: Promise<{ id: string }>;
}) {
	return <AdministrativeReview id={(await params).id} />;
}
