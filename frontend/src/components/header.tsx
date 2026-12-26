"use client";
import Image from "next/image";
import Link from "next/link";
import { usePathname } from "next/navigation";
import type { Role } from "@/lib/types";
import { ChevronDown, LogOut, Repeat2 } from "lucide-react";
import { demoProfiles } from "@/lib/dossiers";
export function Brand({ href = "/" }: { href?: string }) {
	return (
		<Link href={href} className="brand">
			<Image
				src="/assets/estin-logo.png"
				width={80}
				height={32}
				alt="ESTIN"
				unoptimized
			/>
			<span>ESTIN-Master</span>
		</Link>
	);
}
const student = [
	["/etudiant", "Vue d’ensemble"],
	["/etudiant/certifications/nouveau", "Déposer une certification"],
	["/etudiant/stages/nouveau", "Déposer un stage"],
] as const;
export default function Header({
	role,
	testing,
	onSwitch,
	onSignOut,
}: {
	role: Role;
	testing: boolean;
	onSwitch: () => void;
	onSignOut: () => void;
}) {
	const pathname = usePathname();
	const profile = demoProfiles[role];
	return (
		<header className="site-header">
			<div className="header-inner">
				<Brand
					href={role === "student" ? "/etudiant" : "/administration"}
				/>
				{role === "student" && (
					<nav aria-label="Navigation principale">
						<ul>
							{student.map(([id, label]) => (
								<li key={id}>
									<Link
										href={id}
										aria-current={
											pathname === id ? "page" : undefined
										}
									>
										{label}
									</Link>
								</li>
							))}
						</ul>
					</nav>
				)}
				<details
					className="profile"
					onKeyDown={(e) => {
						if (e.key === "Escape") {
							e.currentTarget.open = false;
							e.currentTarget.querySelector("summary")?.focus();
						}
					}}
					onBlur={(e) => {
						if (!e.currentTarget.contains(e.relatedTarget))
							e.currentTarget.open = false;
					}}
				>
					<summary>
						<Image
							className="avatar"
							src={"/assets/avatar-" + role + ".svg"}
							width={36}
							height={36}
							alt=""
						/>
						<span>
							{profile.name}
							<small>{profile.role}</small>
						</span>
						<ChevronDown size={16} aria-hidden />
					</summary>
					<div className="profile-menu">
						{testing && (
							<button
								type="button"
								onClick={(e) => {
									e.currentTarget
										.closest("details")
										?.removeAttribute("open");
									onSwitch();
								}}
							>
								<Repeat2 size={16} aria-hidden />
								Changer d’interface (test)
							</button>
						)}
						<button
							type="button"
							className="profile-sign-out"
							onClick={onSignOut}
						>
							<LogOut size={16} aria-hidden />
							Se déconnecter
						</button>
					</div>
				</details>
			</div>
		</header>
	);
}
