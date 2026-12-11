package lms.service;

import lms.dao.UserDao;
import lms.db.Database;
import lms.model.User;
import lms.util.Passwords;

import java.sql.Connection;
import java.sql.SQLException;

/** Sign-in and staff accounts. */
public class AuthService {

    public static User authenticate(String username, char[] password) throws ServiceException {
        if (username == null || username.trim().isEmpty() || password == null || password.length == 0) {
            throw new ServiceException("Enter both the username and the password.");
        }
        try (Connection c = Database.connect()) {
            String hash = UserDao.findHash(c, username.trim());
            User user = UserDao.findByUsername(c, username.trim());
            if (hash == null || user == null || !Passwords.verify(new String(password), hash)) {
                throw new ServiceException("Wrong username or password.");
            }
            if (!user.active) {
                throw new ServiceException("This account has been disabled. Ask the administrator.");
            }
            return user;
        } catch (SQLException ex) {
            throw new ServiceException("The database could not be reached: " + ex.getMessage(), ex);
        }
    }

    public static void createStaff(User actor, String username, String fullName, String role,
                                   char[] password, boolean active) throws ServiceException {
        requireAdministrator(actor);
        if (username == null || username.trim().length() < 3) {
            throw new ServiceException("The username needs at least 3 characters.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new ServiceException("Enter the staff member's full name.");
        }
        if (!"Administrator".equals(role) && !"Librarian".equals(role)) {
            throw new ServiceException("Choose the role Administrator or Librarian.");
        }
        if (password == null || password.length < 8) {
            throw new ServiceException("The password needs at least 8 characters.");
        }
        try (Connection c = Database.connect()) {
            if (UserDao.findByUsername(c, username.trim()) != null) {
                throw new ServiceException("The username " + username.trim() + " is already used.");
            }
            User u = new User();
            u.username = username.trim();
            u.fullName = fullName.trim();
            u.role = role;
            u.active = active;
            UserDao.insert(c, u, Passwords.hash(new String(password)));
        } catch (SQLException ex) {
            throw new ServiceException("The account could not be saved: " + ex.getMessage(), ex);
        }
    }

    public static void setActive(User actor, int targetUserId, boolean active) throws ServiceException {
        requireAdministrator(actor);
        try (Connection c = Database.connect()) {
            if (!active && UserDao.countAdministrators(c) <= 1) {
                throw new ServiceException("The last active administrator cannot be disabled.");
            }
            UserDao.setActive(c, targetUserId, active);
        } catch (SQLException ex) {
            throw new ServiceException("The account could not be changed: " + ex.getMessage(), ex);
        }
    }

    public static void resetPassword(User actor, int targetUserId, char[] newPassword) throws ServiceException {
        requireAdministrator(actor);
        if (newPassword == null || newPassword.length < 8) {
            throw new ServiceException("The new password needs at least 8 characters.");
        }
        try (Connection c = Database.connect()) {
            UserDao.updatePassword(c, targetUserId, Passwords.hash(new String(newPassword)));
        } catch (SQLException ex) {
            throw new ServiceException("The password could not be changed: " + ex.getMessage(), ex);
        }
    }

    /** Changes the name and the role of an existing account. The last administrator cannot be demoted. */
    public static void updateStaff(User actor, int id, String fullName, String role) throws ServiceException {
        requireAdministrator(actor);
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new ServiceException("Enter the staff member's full name.");
        }
        if (!"Administrator".equals(role) && !"Librarian".equals(role)) {
            throw new ServiceException("Choose the role Administrator or Librarian.");
        }
        try (Connection c = Database.connect()) {
            User target = null;
            for (User u : UserDao.findAll(c)) {
                if (u.id == id) {
                    target = u;
                }
            }
            if (target == null) {
                throw new ServiceException("This account no longer exists.");
            }
            if (target.isAdministrator() && !"Administrator".equals(role)
                    && UserDao.countAdministrators(c) <= 1) {
                throw new ServiceException("This is the last active administrator, so the role cannot change. "
                        + "Make another account an administrator first.");
            }
            UserDao.updateProfile(c, id, fullName.trim(), role);
        } catch (SQLException ex) {
            throw new ServiceException("The account could not be saved: " + ex.getMessage(), ex);
        }
    }

    /**
     * Removes an account that never recorded a loan. The last administrator and any
     * account with desk history are kept, and the message says which rule stopped it.
     */
    public static void deleteStaff(User actor, int id) throws ServiceException {
        requireAdministrator(actor);
        try (Connection c = Database.connect()) {
            User target = null;
            for (User u : UserDao.findAll(c)) {
                if (u.id == id) {
                    target = u;
                }
            }
            if (target == null) {
                throw new ServiceException("This account no longer exists.");
            }
            if (target.isAdministrator() && UserDao.countAdministrators(c) <= 1) {
                throw new ServiceException("This is the last active administrator, so the account cannot be "
                        + "removed. Create another administrator first.");
            }
            int recorded = lms.dao.BorrowingDao.loanCountForStaff(c, id);
            if (recorded > 0) {
                throw new ServiceException("This account recorded " + recorded + " loan"
                        + (recorded == 1 ? "" : "s") + " at the desk, so it stays for the loan history. "
                        + "Disable it instead.");
            }
            UserDao.delete(c, id);
        } catch (SQLException ex) {
            throw new ServiceException("The account could not be removed: " + ex.getMessage(), ex);
        }
    }

    private static void requireAdministrator(User actor) throws ServiceException {
        if (actor == null || !actor.isAdministrator()) {
            throw new ServiceException("Only an administrator can manage staff accounts.");
        }
    }
}
