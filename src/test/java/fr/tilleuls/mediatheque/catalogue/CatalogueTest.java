package fr.tilleuls.mediatheque.catalogue;

import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;

@Epic("Catalogue")
class CatalogueTest {

    private final Catalogue catalogue = new Catalogue();

    private final Document miserables = new Document("L-00001", "Les Misérables", TypeDocument.LIVRE);
    private final Document petitPrince = new Document("L-00002", "Le Petit Prince", TypeDocument.LIVRE);
    private final Document asterix = new Document("B-00001", "Astérix chez les Bretons", TypeDocument.BD);

    CatalogueTest() {
        catalogue.ajouter(miserables);
        catalogue.ajouter(petitPrince);
        catalogue.ajouter(asterix);
    }

    @Test
    @Feature("Rechercher dans le catalogue")
    @Story("La recherche ignore les majuscules et les accents")
    @Severity(SeverityLevel.NORMAL)
    void la_recherche_ignore_les_majuscules_et_les_accents() {
        assertEquals(List.of(miserables), catalogue.rechercherParTitre("MISERABLES", 20));
        assertEquals(List.of(asterix), catalogue.rechercherParTitre("asterix", 20));
    }

    @Test
    @Feature("Rechercher dans le catalogue")
    @Story("La recherche trouve un mot au milieu du titre")
    @Severity(SeverityLevel.NORMAL)
    void la_recherche_trouve_un_mot_au_milieu_du_titre() {
        assertEquals(List.of(petitPrince), catalogue.rechercherParTitre("petit", 20));
    }

    @Test
    @Feature("Rechercher dans le catalogue")
    @Story("La recherche respecte le nombre maximal de résultats demandé")
    @Severity(SeverityLevel.NORMAL)
    void la_recherche_renvoie_au_plus_le_nombre_demande() {
        assertEquals(List.of(miserables, petitPrince), catalogue.rechercherParTitre("le", 2));
    }

    @Test
    @Feature("Rechercher dans le catalogue")
    @Story("Une recherche sans résultat renvoie une liste vide")
    @Severity(SeverityLevel.MINOR)
    void la_recherche_sans_resultat_renvoie_une_liste_vide() {
        assertEquals(List.of(), catalogue.rechercherParTitre("Germinal", 20));
    }

    @Test
    @Feature("Consulter le catalogue")
    @Story("Un document est retrouvé par son code")
    @Severity(SeverityLevel.NORMAL)
    void on_trouve_un_document_par_son_code() {
        assertEquals(Optional.of(asterix), catalogue.parCode("B-00001"));
        assertEquals(Optional.empty(), catalogue.parCode("X-99999"));
    }

    @Test
    @Feature("Gérer le catalogue")
    @Story("Chaque opération libère le catalogue pour les threads suivants")
    @Severity(SeverityLevel.NORMAL)
    void chaque_operation_libere_le_catalogue_pour_les_threads_suivants() {
        Document germinal = new Document("L-00003", "Germinal", TypeDocument.LIVRE);
        assertTimeoutPreemptively(Duration.ofSeconds(1), () -> {
            dansUnAutreThread(() -> catalogue.parCode("L-00001"));
            dansUnAutreThread(() -> catalogue.ajouter(germinal));
            dansUnAutreThread(() -> catalogue.rechercherParTitre("germinal", 20));
            dansUnAutreThread(catalogue::taille);
            dansUnAutreThread(() -> catalogue.ajouter(germinal));
        });
        assertEquals(5, catalogue.taille());
    }

    private static void dansUnAutreThread(Runnable operation) throws Exception {
        CompletableFuture.runAsync(operation, runnable -> new Thread(runnable).start())
                .get(1, TimeUnit.SECONDS);
    }

    @Test
    @Feature("Gérer le catalogue")
    @Story("La taille du catalogue compte les documents ajoutés")
    @Severity(SeverityLevel.MINOR)
    void la_taille_compte_les_documents_ajoutes() {
        assertEquals(3, catalogue.taille());
    }
}
