package core;
<<<<<<< HEAD

public class Admin extends User {

=======
import core.User;


// uding inheritance we will grant permision to admin to use data of user class
public class Admin extends User {

    // creating constructor of admin 
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
    public Admin(String name, String email) {
        super(name, email, "ADMIN");
    }

<<<<<<< HEAD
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
=======
    // creating method for approvemethod
    public void approvePet(Pet p) {
        System.out.println("\nAdmin " + name + " approved the pet for adoption.");
    }

   // method for showdetails 
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
    public void showDetails() {
        System.out.println("\n(Admin Account)");
        super.showDetails();
    }
<<<<<<< HEAD
}
=======
}
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
