package dz.estin.master.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CoreConfig {

    @Bean
    public Clock clock(AppProperties properties) {
        return Clock.system(ZoneId.of(properties.zone()));
    }

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ESTIN-Master API")
                        .version("v1")
                        .description("""
                                Gestion des certifications, des stages et de l'admissibilité au Master (SIG ESTIN).

                                Authentification : appelez `POST /api/v1/auth/login`, copiez `data.accessToken`, \
                                puis cliquez sur **Authorize** et collez le jeton.

                                Comptes de démonstration (profil dev, mot de passe `Estin2026dev`) : \
                                `etudiant.demo@estin.dz`, `examinateur.demo@estin.dz`, `admin.demo@estin.dz`, \
                                `superadmin.demo@estin.dz`.

                                Toutes les réponses suivent le format `{ success, data, message }` ou \
                                `{ success: false, error: { code, message, details } }`.
                                """))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
