"use client";
import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { sessionDestination, testMode, writeRole } from "@/lib/demo-session";
import { apiUrl, login } from "@/lib/api";
import Image from "next/image";
import { Brand } from "./header";
import { Button, Field, FormError } from "./ui";
export default function Login() {
	const router = useRouter();
	const [errors, setErrors] = useState({ email: "", password: "" });
	const testing = testMode;
	const enabled = testing || !!apiUrl;
	const [failure, setFailure] = useState("");
	const [pending, setPending] = useState(false);

	async function onLogin(event: FormEvent<HTMLFormElement>) {
		event.preventDefault();
		if (!enabled || pending) return;
		setFailure("");
		const form = event.currentTarget;
		const email = form.elements.namedItem("email") as HTMLInputElement;
		const password = form.elements.namedItem(
			"password",
		) as HTMLInputElement;
		const next = { email: "", password: "" };
		if (!email.value.trim()) next.email = "Saisissez votre adresse e-mail.";
		else if (
			email.validity.typeMismatch ||
			!email.value.trim().toLowerCase().endsWith("@estin.dz")
		) {
			next.email =
				"Utilisez une adresse institutionnelle se terminant par @estin.dz.";
		}
		if (!password.value) next.password = "Saisissez votre mot de passe.";
		setErrors(next);
		if (next.email || next.password) {
			(next.email ? email : password).focus();
			return;
		}
		if (testing) {
			writeRole("student");
			router.replace("/etudiant");
			return;
		}
		setPending(true);
		try {
			const role = await login(email.value.trim(), password.value);
			writeRole(role);
			router.replace(sessionDestination(role));
		} catch (error) {
			setFailure((error as Error).message);
			setPending(false);
		}
	}
	return (
		<main className="login-page">
			<section className="card stack login-card">
				<Brand />
				<div>
					<h1>Connexion</h1>
					<p className="muted">
						Accédez à vos dossiers avec votre compte institutionnel
						ESTIN.
					</p>
				</div>
				<form noValidate className="stack" onSubmit={onLogin}>
					<Field label="E-mail">
						<input
							name="email"
							type="email"
							autoComplete={testing ? "off" : "username"}
							placeholder="prenom.nom@estin.dz"
							disabled={!enabled}
							required
							aria-invalid={!!errors.email || undefined}
							aria-describedby={
								errors.email ? "email-error" : undefined
							}
							onChange={() =>
								setErrors((previous) => ({
									...previous,
									email: "",
								}))
							}
						/>
						<FormError id="email-error">{errors.email}</FormError>
					</Field>
					<Field label="Mot de passe">
						<input
							name="password"
							type="password"
							autoComplete={testing ? "off" : "current-password"}
							placeholder={
								testing
									? "Saisir un mot de passe fictif"
									: "Saisir votre mot de passe"
							}
							disabled={!enabled}
							required
							aria-invalid={!!errors.password || undefined}
							aria-describedby={
								errors.password ? "password-error" : undefined
							}
							onChange={() =>
								setErrors((previous) => ({
									...previous,
									password: "",
								}))
							}
						/>
						<FormError id="password-error">
							{errors.password}
						</FormError>
					</Field>
					<FormError id="login-error">{failure}</FormError>
					<Button type="submit" disabled={!enabled || pending}>
						{pending ? "Connexion…" : "Se connecter"}
					</Button>
					<Button
						type="button"
						variant="outlined"
						className="google-sign-in"
						disabled
						aria-describedby="google-login-note"
					>
						<Image
							src="/assets/google.svg"
							width={18}
							height={18}
							alt=""
							unoptimized
						/>
						Se connecter avec Google
					</Button>
					<p className="muted small" id="google-login-note">
						La connexion Google sera disponible après configuration.
					</p>
					{testing ? (
						<p className="muted small">
							Mode test · Utilisez une adresse ESTIN et un mot de
							passe fictifs.
						</p>
					) : apiUrl ? null : (
						<p className="muted small">
							La connexion institutionnelle sera disponible après
							l’intégration au SIG ESTIN.
						</p>
					)}
				</form>
			</section>
		</main>
	);
}
