import type { MetadataRoute } from "next";

export default function sitemap(): MetadataRoute.Sitemap {
	// All application routes are excluded from indexing.
	return [];
}
