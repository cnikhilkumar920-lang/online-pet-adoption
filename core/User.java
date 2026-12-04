package core;

<<<<<<< HEAD
=======
// User class with Encapsulation + Getters for JDBC
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
public class User {

    protected String name;
    protected String email;
    protected String role;
<<<<<<< HEAD
    private String salt;
    private String passwordHash;

    public User(String name, String email, String role) {
        this(name, email, role, "", "");
    }

    public User(String name, String email, String role, String salt, String passwordHash) {
        this.name = (name == null) ? "" : name.trim();
        this.email = (email == null) ? "" : email.trim().toLowerCase();
        this.role = (role == null) ? "" : role.trim().toUpperCase();
        this.salt = (salt == null) ? "" : salt;
        this.passwordHash = (passwordHash == null) ? "" : passwordHash;
    }

    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getSalt() { return salt; }
    public String getPasswordHash() { return passwordHash; }

    public void setCredentials(String salt, String passwordHash) {
        this.salt = (salt == null) ? "" : salt;
        this.passwordHash = (passwordHash == null) ? "" : passwordHash;
    }

=======

    // Constructor
    public User(String name, String email, String role) {
        this.name = name;
        this.email = email;
        this.role = role;
    }

    // Getters (required for DAO)
    public String getName() {
        return name;
    }
    public String getEmail() {
        return email;
    }
    public String getRole() {
        return role;
    }

    // Display Method
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
    public void showDetails() {
        System.out.println("\nUser Name: " + name);
        System.out.println("Email: " + email);
        System.out.println("Role: " + role);
    }
<<<<<<< HEAD

    @Override
    public String toString() {
        return name + " (" + email + ", " + role + ")";
    }
=======
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
}
