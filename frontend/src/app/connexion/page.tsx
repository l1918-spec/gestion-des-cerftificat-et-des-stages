import type { Metadata } from "next";
import Login from "@/components/login";
export const metadata: Metadata = {
	title: "Connexion",
	description: "Connexion institutionnelle au module ESTIN-Master.",
	robots: { index: false, follow: false },
};
export default function LoginPage() {
	return <Login />;
}
