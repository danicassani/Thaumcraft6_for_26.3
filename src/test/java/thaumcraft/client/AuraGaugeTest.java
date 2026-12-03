package thaumcraft.client;

import org.junit.jupiter.api.Test;
import thaumcraft.aura.AuraCell;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AuraGaugeTest {
    @Test void emptyTubeKeepsItsBaseMarker(){
        assertEquals(new AuraGauge.Levels(74,74,45),AuraGauge.levels(new AuraCell(224,0,0)));
    }

    @Test void fluxStacksAboveVisUsingTheOriginalScale(){
        assertEquals(new AuraGauge.Levels(48,43,45),AuraGauge.levels(new AuraCell(224,212.9F,44.8F)));
    }

    @Test void excessAuraFitsInsideTheTubeWithoutLosingItsProportions(){
        assertEquals(new AuraGauge.Levels(42,10,42),AuraGauge.levels(new AuraCell(500,AuraCell.MAX,AuraCell.MAX)));
    }
}
