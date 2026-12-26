import type { Metadata } from "next";
import { AdministrativeQueue } from "@/components/reviewer";
export const metadata: Metadata = { title: "File d’examen" };
export default function QueuePage() {
	return <AdministrativeQueue />;
}
