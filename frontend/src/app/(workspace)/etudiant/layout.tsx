import type { ReactNode } from "react";
import { RoleGate } from "@/components/workspace-context";
export default function StudentLayout({ children }: { children: ReactNode }) {
	return <RoleGate role="student">{children}</RoleGate>;
}
