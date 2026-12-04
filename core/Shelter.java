package core;
<<<<<<< HEAD
=======
import core.User;
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929

public class Shelter extends User {

    public Shelter(String name, String email) {
        super(name, email, "SHELTER");
    }

<<<<<<< HEAD
    public Shelter(String name, String email, String salt, String passwordHash) {
        super(name, email, "SHELTER", salt, passwordHash);
    }

    public void listPet(Pet pet) {
        if (pet == null) {
            return;
        }
=======
    // Shelter specific functionality
    public void listPet(Pet pet) {
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
        System.out.println("\nShelter " + name + " listed a new pet for adoption!");
        pet.showPetDetails();
    }

    @Override
    public void showDetails() {
        System.out.println("\n(Shelter Account)");
        super.showDetails();
    }
}
