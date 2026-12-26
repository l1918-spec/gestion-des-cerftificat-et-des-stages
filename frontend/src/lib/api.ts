import type { Role } from "./types";

export const apiUrl = process.env.NEXT_PUBLIC_API_URL?.replace(/\/$/, "") ?? "";
export const tokenKey = "estin-access-token";

export async function login(email: string, password: string): Promise<Role> {
	const response = await fetch(`${apiUrl}/api/v1/auth/login`, {
		method: "POST",
		headers: { "Content-Type": "application/json" },
		body: JSON.stringify({ email, password }),
	}).catch(() => {
		throw new Error("Serveur injoignable. Réessayez plus tard.");
	});
	const body = await response.json().catch(() => null);
	if (!response.ok || !body?.data?.accessToken) {
		throw new Error(body?.message ?? "Connexion impossible.");
	}
	sessionStorage.setItem(tokenKey, body.data.accessToken);
	return body.data.user.role === "STUDENT" ? "student" : "reviewer";
}
