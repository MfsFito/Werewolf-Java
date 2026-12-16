package dao.contracts;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.MatchResult;
import model.enums.Faction;
import model.enums.RoleType;

public interface MatchDao {

    boolean insert(MatchResult result) throws SQLException;

    MatchResult findById(int matchId) throws SQLException;

    ArrayList<MatchResult> findAll() throws SQLException;

    boolean update(MatchResult result) throws SQLException;

    boolean delete(int matchId) throws SQLException;

    boolean saveResult(
            MatchResult result,
            List<Integer> accountIds,
            List<Faction> factions,
            List<RoleType> roleTypes
    ) throws SQLException;

    ArrayList<MatchResult> getHistory(int accountId) throws SQLException;
}
