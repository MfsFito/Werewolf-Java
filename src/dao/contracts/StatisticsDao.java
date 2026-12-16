package dao.contracts;

import java.sql.SQLException;
import java.util.ArrayList;
import model.PlayerStatistics;

public interface StatisticsDao {

    boolean insert(PlayerStatistics stats) throws SQLException;

    PlayerStatistics findById(int accountId) throws SQLException;

    ArrayList<PlayerStatistics> findAll() throws SQLException;

    boolean update(PlayerStatistics stats) throws SQLException;

    boolean delete(int accountId) throws SQLException;

    ArrayList<PlayerStatistics> getLeaderboard(int limit) throws SQLException;
}
