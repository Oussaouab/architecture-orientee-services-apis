package ma.uae.faculte.auth.controller;

import com.nimbusds.jose.jwk.JWKSet;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Contrôleur exposant le jeu de clés publiques JSON Web Key Set (JWKS) pour les Resource Servers.
 */
@RestController
@Tag(name = "JWKS", description = "Publication des clés publiques RSA pour vérification distribuée des JWT")
public class JwkController {

    private final JWKSet publicJwkSet;

    public JwkController(JWKSet publicJwkSet) {
        this.publicJwkSet = publicJwkSet;
    }

    @Operation(summary = "Récupérer le JWKS public", description = "Retourne exclusivement les paramètres publics RSA (kty, n, e, kid, alg, use).")
    @ApiResponse(responseCode = "200", description = "JWKS public retourné")
    @GetMapping(value = "/.well-known/jwks.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> jwks() {
        return publicJwkSet.toJSONObject();
    }
}
