import type { ReactNode } from "react";
import { RoleGate } from "@/components/workspace-context";
export default function AdminLayout({ children }: { children: ReactNode }) {
	return <RoleGate role="reviewer">{children}</RoleGate>;
}
