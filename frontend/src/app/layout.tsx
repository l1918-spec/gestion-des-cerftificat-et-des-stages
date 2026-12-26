import "./globals.css";
import type { Metadata } from "next";
import type { ReactNode } from "react";
const origin = process.env.ESTIN_SITE_URL;
export const metadata: Metadata = {
	...(origin ? { metadataBase: new URL(origin) } : {}),
	title: {
		default: "ESTIN-Master · Certifications et stages",
		template: "%s | ESTIN-Master",
	},
	description:
		"Déposez vos certifications et stages, suivez vos justificatifs et consultez votre admissibilité au master de l’ESTIN.",
	robots: { index: false, follow: false },
	applicationName: "ESTIN-Master",
	openGraph: {
		...(origin ? { url: "/" } : {}),
		type: "website",
		locale: "fr_DZ",
		siteName: "ESTIN-Master",
		title: "ESTIN-Master · Certifications et stages",
		description:
			"Suivi des dossiers et de l’admissibilité au master de l’ESTIN.",
	},
	icons: {
		icon: {
			url: "/assets/estin-favicon.png",
			type: "image/png",
			sizes: "64x64",
		},
	},
};
export default function RootLayout({ children }: { children: ReactNode }) {
	return (
		<html lang="fr">
			<body>{children}</body>
		</html>
	);
}
