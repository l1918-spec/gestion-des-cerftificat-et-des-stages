import type { Metadata } from "next";
import { StudentDashboard } from "@/components/student";
export const metadata: Metadata = { title: "Vue d’ensemble" };
export default function StudentPage() {
	return <StudentDashboard />;
}
