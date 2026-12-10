package core;

public class Admin extends User {

    public Admin(String name, String email) {
        super(name, email, "ADMIN");
    }

    public Admin(String name, String email, String salt, String passwordHash) {
        super(name, email, "ADMIN", salt, passwordHash);
    }

    public boolean approvePet(Pet p) {
        if (p == null || !Pet.STATUS_PENDING.equalsIgnoreCase(p.getStatus())) {
            return false;
        }
        p.setStatus(Pet.STATUS_ADOPTED);
        System.out.println("\nAdmin " + name + " approved adoption for pet: " + p.getName() + " (Status -> Adopted)");
        return true;
    }

    public boolean rejectPet(Pet p) {
        if (p == null || !Pet.STATUS_PENDING.equalsIgnoreCase(p.getStatus())) {
            return false;
        }
        p.setStatus(Pet.STATUS_AVAILABLE);
        p.setApplicantEmail("");
        System.out.println("\nAdmin " + name + " rejected application for pet: " + p.getName() + " (Status -> Available)");
        return true;
    }

    @Override
    public void showDetails() {
        System.out.println("\n(Admin Account)");
        super.showDetails();
    }
}
