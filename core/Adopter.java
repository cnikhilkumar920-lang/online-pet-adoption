package core;

public class Adopter extends User {

    public Adopter(String name, String email) {
        super(name, email, "ADOPTER");
    }

    public Adopter(String name, String email, String salt, String passwordHash) {
        super(name, email, "ADOPTER", salt, passwordHash);
    }

    public boolean applyForPet(Pet p) {
        if (p == null || !Pet.STATUS_AVAILABLE.equalsIgnoreCase(p.getStatus())) {
            return false;
        }
        p.setStatus(Pet.STATUS_PENDING);
        p.setApplicantEmail(this.email);
        System.out.println("\n" + name + " applied for pet: " + p.getName() + " (Status -> Pending)");
        return true;
    }

    @Override
    public void showDetails() {
        System.out.println("\n(Adopter Account)");
        super.showDetails();
    }
}
