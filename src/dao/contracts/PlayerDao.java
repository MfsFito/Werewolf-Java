package dao.contracts;

import java.sql.SQLException;
import java.util.ArrayList;
import model.PlayerAccount;
import model.enums.AccountStatus;

public interface PlayerDao {

    boolean insert(PlayerAccount account) throws SQLException;

    PlayerAccount findById(int accountId) throws SQLException;

    ArrayList<PlayerAccount> findAll() throws SQLException;

    boolean update(PlayerAccount account) throws SQLException;

    boolean delete(int accountId) throws SQLException;

    PlayerAccount findByUsername(String username) throws SQLException;

    boolean updateStatus(int accountId, AccountStatus status) throws SQLException;
}
