"use client";
import {
	createContext,
	useContext,
	useEffect,
	useState,
	useSyncExternalStore,
	type ReactNode,
} from "react";
import { useRouter } from "next/navigation";
import Header from "./header";
import { seedDossiers } from "@/lib/dossiers";
import {
	readRole,
	sessionDestination,
	subscribeRole,
	testMode,
	writeRole,
} from "@/lib/demo-session";
import type { Dossier, Role } from "@/lib/types";

type Store = { dossiers: Dossier[]; write: (dossier: Dossier) => void };
const WorkspaceContext = createContext<Store | null>(null);
const serverRole = () => undefined;
export function useWorkspace() {
	const context = useContext(WorkspaceContext);
	if (!context) throw new Error("Workspace provider is missing");
	return context;
}
export function RoleGate({
	role,
	children,
}: {
	role: Role;
	children: ReactNode;
}) {
	const current = useSyncExternalStore(subscribeRole, readRole, serverRole);
	const router = useRouter();
	useEffect(() => {
		if (current && current !== role)
			router.replace(sessionDestination(current));
	}, [current, role, router]);
	return current === role ? children : null;
}
export function WorkspaceProvider({ children }: { children: ReactNode }) {
	const router = useRouter();
	const role = useSyncExternalStore(subscribeRole, readRole, serverRole);
	const [dossiers, setDossiers] = useState(seedDossiers);
	useEffect(() => {
		if (role === null) router.replace("/connexion");
	}, [role, router]);
	function write(dossier: Dossier) {
		setDossiers((items) =>
			items.some((item) => item.id === dossier.id)
				? items.map((item) => (item.id === dossier.id ? dossier : item))
				: [dossier, ...items],
		);
	}
	function changeSession(next: Role | null) {
		if (!testMode && next !== null) return;
		if (next === null) setDossiers(seedDossiers);
		writeRole(next);
		router.replace(sessionDestination(next));
	}
	if (!role)
		return (
			<main className="main">
				<p className="muted">Ouverture de l’espace de travail…</p>
			</main>
		);
	return (
		<WorkspaceContext.Provider value={{ dossiers, write }}>
			<Header
				role={role}
				testing={testMode}
				onSwitch={() =>
					changeSession(role === "student" ? "reviewer" : "student")
				}
				onSignOut={() => changeSession(null)}
			/>
			<main className="main stack">{children}</main>
		</WorkspaceContext.Provider>
	);
}
