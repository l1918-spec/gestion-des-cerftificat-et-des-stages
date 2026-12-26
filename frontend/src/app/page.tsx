"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { readRole, sessionDestination } from "@/lib/demo-session";

export default function HomePage() {
	const router = useRouter();

	useEffect(() => {
		router.replace(sessionDestination(readRole()));
	}, [router]);

	return null;
}
