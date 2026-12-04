package core;

<<<<<<< HEAD
public class Pet {

    public static final String STATUS_AVAILABLE = "Available";
    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_ADOPTED = "Adopted";

=======
// Pet Model Class with Encapsulation + JDBC support
public class Pet {

>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
    private int id;
    private String name;
    private String type;
    private String status;
<<<<<<< HEAD
    private String applicantEmail;

    public Pet(int id, String name, String type, String status) {
        this(id, name, type, status, "");
    }

    public Pet(int id, String name, String type, String status, String applicantEmail) {
        if (id <= 0) {
            throw new IllegalArgumentException("Pet ID must be a positive integer.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Pet name cannot be empty.");
        }
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Pet species/type cannot be empty.");
        }
        this.id = id;
        this.name = name.trim();
        this.type = type.trim();
        setStatus(status);
        this.applicantEmail = (applicantEmail == null) ? "" : applicantEmail.trim();
    }

    public int getId() { return id; }
    public String getName() { return name; }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Pet name cannot be empty.");
        }
        this.name = name.trim();
    }

    public String getType() { return type; }

    public void setType(String type) {
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Pet species/type cannot be empty.");
        }
        this.type = type.trim();
    }

    public String getSpecies() { return type; }
    public String getStatus() { return status; }

    public void setStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            this.status = STATUS_AVAILABLE;
            return;
        }
        String normalized = status.trim();
        if (normalized.equalsIgnoreCase(STATUS_AVAILABLE)) {
            this.status = STATUS_AVAILABLE;
        } else if (normalized.equalsIgnoreCase(STATUS_PENDING)) {
            this.status = STATUS_PENDING;
        } else if (normalized.equalsIgnoreCase(STATUS_ADOPTED)) {
            this.status = STATUS_ADOPTED;
        } else {
            throw new IllegalArgumentException("Invalid pet status: " + status);
        }
    }

    public String getApplicantEmail() { return applicantEmail; }

    public void setApplicantEmail(String applicantEmail) {
        this.applicantEmail = (applicantEmail == null) ? "" : applicantEmail.trim();
    }

    public void showPetDetails() {
        System.out.println("Pet ID: " + id);
        System.out.println("Name: " + name);
        System.out.println("Species: " + type);
        System.out.println("Status: " + status);
        if (!applicantEmail.isEmpty()) {
            System.out.println("Applicant: " + applicantEmail);
        }
    }

    @Override
    public String toString() {
        return "Pet{id=" + id + ", name='" + name + "', type='" + type
                + "', status='" + status + "', applicant='" + applicantEmail + "'}";
=======

    // Constructor
    public Pet(int id, String name, String type, String status) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.status = status;
    }

    // Getters (required for DAO + DB access)
    public int getId() {
        return id;
    }
    public String getName() {
        return name;
    }
    public String getType() {
        return type;
    }
    public String getStatus() {
        return status;
    }

    // Display Pet details
    public void showPetDetails() {
        System.out.println("Pet ID: " + id);
        System.out.println("Name: " + name);
        System.out.println("Type: " + type);
        System.out.println("Status: " + status);
    }

    public String getSpecies() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getSpecies'");
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
    }
}
