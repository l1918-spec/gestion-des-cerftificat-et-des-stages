import type { MetadataRoute } from "next";
export default function robots(): MetadataRoute.Robots {
	const origin = process.env.ESTIN_SITE_URL;
	return {
		rules: { userAgent: "*", allow: "/" },
		...(origin ? { sitemap: new URL("/sitemap.xml", origin).href } : {}),
	};
}
