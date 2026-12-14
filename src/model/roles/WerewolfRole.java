package model.roles;

import model.NightAction;
import model.NightState;
import model.Player;
import model.VoteRecord;
import model.contracts.NightActionable;
import model.enums.ActionType;
import model.enums.Faction;
import model.enums.RoleType;
import model.enums.VoteType;

public class WerewolfRole extends Role implements NightActionable {

    public WerewolfRole() {
        super(RoleType.WEREWOLF, Faction.VILLAIN);
    }

    @Override
    public ActionType getNightAction() {
        return ActionType.KILL;
    }

    @Override
    public boolean executeNightAction(NightState nightState, NightAction action, Player target) {
        if (nightState == null || action == null || target == null) {
            return false;
        }
        if (target.getRole() != null && target.getRole().getRoleType() == RoleType.WEREWOLF) {
            return false;
        }
        nightState.submitWerewolfVote(new VoteRecord(action.getActorId(), target.getId(), VoteType.WEREWOLF_KILL));
        return true;
    }
}
