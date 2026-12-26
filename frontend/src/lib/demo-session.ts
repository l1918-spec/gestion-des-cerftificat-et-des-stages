import { apiUrl, tokenKey } from "./api";
import type { Role } from "./types";
const key = "estin-demo-role";
const eventName = "estin-demo-session";
export const testMode = process.env.NEXT_PUBLIC_ESTIN_TEST_MODE === "true";
export function readRole(): Role | null {
	if (!testMode && !(apiUrl && sessionStorage.getItem(tokenKey))) return null;
	const value = sessionStorage.getItem(key);
	return value === "student" || value === "reviewer" ? value : null;
}
export function writeRole(role: Role | null) {
	if (role && (testMode || apiUrl)) sessionStorage.setItem(key, role);
	else {
		sessionStorage.removeItem(key);
		sessionStorage.removeItem(tokenKey);
	}
	window.dispatchEvent(new Event(eventName));
}
export function subscribeRole(listener: () => void) {
	window.addEventListener(eventName, listener);
	return () => window.removeEventListener(eventName, listener);
}

export function sessionDestination(role: Role | null) {
	if (role === "student") return "/etudiant";
	if (role === "reviewer") return "/administration";
	return "/connexion";
}
