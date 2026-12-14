package model.roles;

import model.NightAction;
import model.NightState;
import model.Player;
import model.contracts.NightActionable;
import model.enums.ActionType;
import model.enums.Faction;
import model.enums.RoleType;

public class FramerRole extends Role implements NightActionable {

    public FramerRole() {
        super(RoleType.FRAMER, Faction.VILLAIN);
    }

    @Override
    public ActionType getNightAction() {
        return ActionType.FRAME;
    }

    @Override
    public boolean executeNightAction(NightState nightState, NightAction action, Player target) {
        if (nightState == null || target == null || nightState.getFramerTargetId() != -1) {
            return false;
        }
        nightState.setFramerTargetId(target.getId());
        return true;
    }
}
