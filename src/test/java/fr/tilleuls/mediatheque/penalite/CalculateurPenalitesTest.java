package fr.tilleuls.mediatheque.penalite;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;

@Epic("Pénalités")
class CalculateurPenalitesTest {

    private static final LocalDate RETOUR_PREVU = LocalDate.of(2026, 3, 10);

    private final GrilleTarifaire grille = new GrilleTarifaire(
            Map.of(TypeDocument.LIVRE, new BigDecimal("0.20"),
                   TypeDocument.DVD, new BigDecimal("0.30")),
            new BigDecimal("5.00"),
            3);

    private final CalculateurPenalites calculateur = new CalculateurPenalites(grille);

    private final Adherent adulte = new Adherent("A-0042", "Jeanne Martin", Categorie.ADULTE);

    private Emprunt empruntDe(TypeDocument type) {
        Document document = new Document("D-0001", "Un document", type);
        return new Emprunt(adulte, document, RETOUR_PREVU.minusDays(type.dureeEmpruntJours()), RETOUR_PREVU);
    }

    @Test
    @Feature("Calculer une pénalité")
    @Story("Aucune pénalité n'est appliquée si le document est rendu à temps")
    @Severity(SeverityLevel.NORMAL)
    void pas_de_penalite_si_le_document_est_rendu_a_temps() {
        assertEquals(new BigDecimal("0.00"), calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU));
    }

    @Test
    @Feature("Calculer une pénalité")
    @Story("Aucune pénalité n'est appliquée si le document est rendu en avance")
    @Severity(SeverityLevel.NORMAL)
    void pas_de_penalite_si_le_document_est_rendu_en_avance() {
        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.minusDays(4)));
    }

    @Test
    @Feature("Calculer une pénalité")
    @Story("Le retard au-delà de la tolérance est facturé")
    @Severity(SeverityLevel.CRITICAL)
    void un_retard_au_dela_de_la_tolerance_est_facture() {
        assertEquals(new BigDecimal("0.60"),
                calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.plusDays(6)));
    }

    @Test
    @Feature("Calculer une pénalité")
    @Story("Cinq jours de retard produisent deux jours facturés")
    @Severity(SeverityLevel.CRITICAL)
    void exemple_de_la_spec_cinq_jours_de_retard_donnent_deux_jours_factures() {
        assertEquals(new BigDecimal("0.40"),
                calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.plusDays(5)));
    }

    @Test
    @Feature("Calculer une pénalité")
    @Story("Trois jours de retard restent dans la tolérance")
    @Severity(SeverityLevel.NORMAL)
    void trois_jours_de_retard_restent_dans_la_tolerance() {
        Adherent adherente = new Adherent("A-1187", "Martine Lefèvre", Categorie.ADULTE);
        Document livre = new Document("L-0420", "Le Petit Prince", TypeDocument.LIVRE);
        Emprunt emprunt = new Emprunt(adherente, livre, LocalDate.of(2026, 9, 22), LocalDate.of(2026, 10, 13));

        assertEquals(new BigDecimal("0.00"), calculateur.calculer(emprunt, LocalDate.of(2026, 10, 16)));
    }

    @Test
    @Feature("Calculer une pénalité")
    @Story("Un enfant ne paie pas de pénalité")
    @Severity(SeverityLevel.CRITICAL)
    void un_enfant_ne_paie_jamais_de_penalite() {
        Adherent enfant = new Adherent("E-0007", "Léo Martin", Categorie.ENFANT);
        Document livre = new Document("L-0001", "Le Petit Prince", TypeDocument.LIVRE);
        Emprunt emprunt = new Emprunt(enfant, livre, RETOUR_PREVU.minusDays(21), RETOUR_PREVU);

        assertEquals(new BigDecimal("0.00"), calculateur.calculer(emprunt, RETOUR_PREVU.plusDays(20)));
    }

    @ParameterizedTest
    @EnumSource(value = Categorie.class, mode = EnumSource.Mode.EXCLUDE, names = "ENFANT")
    @Feature("Calculer une pénalité")
    @Story("Dix jours de retard sur un livre coûtent 1,40 euro")
    @Severity(SeverityLevel.CRITICAL)
    void dix_jours_de_retard_sur_un_livre_coutent_1_40(Categorie categorie) {
        Adherent adherent = new Adherent("A-0100", "Adhérent de test", categorie);
        Document livre = new Document("L-0100", "Un livre", TypeDocument.LIVRE);
        Emprunt emprunt = new Emprunt(adherent, livre, RETOUR_PREVU.minusDays(21), RETOUR_PREVU);

        // 10 jours de retard - 3 jours de tolérance = 7 jours à 0,20 €
        assertEquals(new BigDecimal("1.40"), calculateur.calculer(emprunt, RETOUR_PREVU.plusDays(10)));
    }

    @Test
    @Feature("Calculer une pénalité")
    @Story("Le montant de la pénalité ne dépasse pas le plafond")
    @Severity(SeverityLevel.CRITICAL)
    void la_penalite_est_plafonnee() {
        assertEquals(new BigDecimal("5.00"),
                calculateur.calculer(empruntDe(TypeDocument.DVD), RETOUR_PREVU.plusDays(60)));
    }
}
