package thaumcraft.research;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ResearchFeedbackTest {
    @Test void openingTheBookDoesNotMarkFirstStepsAsNewResearch(){
        var before=KnowledgeState.EMPTY;
        assertTrue(ResearchFeedback.between(before,before.flag("!gotthaumonomicon")).isEmpty());
    }

    @Test void gainsAreGroupedByWholeUnitAndDiscipline(){
        var before=KnowledgeState.EMPTY.addPoints("OBSERVATION","BASICS",13).addPoints("THEORY","ALCHEMY",31);
        var after=before.addPoints("OBSERVATION","BASICS",4).addPoints("OBSERVATION","GOLEMANCY",15)
            .addPoints("THEORY","ALCHEMY",65);
        assertEquals(List.of(
            new ResearchFeedback.Notice(ResearchFeedback.Kind.OBSERVATION,0,1),
            new ResearchFeedback.Notice(ResearchFeedback.Kind.THEORY,2,3)),ResearchFeedback.between(before,after));
    }

    @Test void partialGainsSpendingAndResendingDoNotCreateNotices(){
        var before=KnowledgeState.EMPTY.addPoints("THEORY","BASICS",35);
        assertTrue(ResearchFeedback.between(before,before.addPoints("THEORY","BASICS",1)).isEmpty());
        assertTrue(ResearchFeedback.between(before,before.addPoints("THEORY","BASICS",-32)).isEmpty());
        assertTrue(ResearchFeedback.between(before,before).isEmpty());
    }

    @Test void completingAResearchAndUnlockingItsAddendumAreSeparateEvents(){
        var entry=ResearchCatalog.BY_KEY.get("KNOWLEDGETYPES");
        int index=ResearchCatalog.ENTRIES.indexOf(entry);
        var complete=KnowledgeState.EMPTY.stage(entry.key(),entry.stages().size()+1);
        assertTrue(ResearchFeedback.between(KnowledgeState.EMPTY,complete).contains(
            new ResearchFeedback.Notice(ResearchFeedback.Kind.COMPLETE,index,1)));
        assertTrue(ResearchFeedback.between(complete,complete).isEmpty());

        var addendumEntry=ResearchCatalog.BY_KEY.get("SEALCOLLECT");
        var addendum=addendumEntry.addenda().getFirst();
        var state=KnowledgeState.EMPTY.stage(addendumEntry.key(),addendumEntry.stages().size()+1);
        var unlock=ResearchCatalog.BY_KEY.get("UNLOCKGOLEMANCY");
        state=state.stage(unlock.key(),unlock.stages().size()+1);
        var expanded=state;
        for(var key:addendum.research()){
            var requirement=ResearchCatalog.BY_KEY.get(key);
            expanded=expanded.stage(key,requirement.stages().size()+1);
        }
        assertTrue(ResearchFeedback.between(state,expanded).contains(new ResearchFeedback.Notice(
            ResearchFeedback.Kind.ADDENDUM,ResearchCatalog.ENTRIES.indexOf(addendumEntry),1)));
    }
}
