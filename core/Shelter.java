package core;

public class Shelter extends User {

    public Shelter(String name, String email) {
        super(name, email, "SHELTER");
    }

    public Shelter(String name, String email, String salt, String passwordHash) {
        super(name, email, "SHELTER", salt, passwordHash);
    }

    public void listPet(Pet pet) {
        if (pet == null) {
            return;
        }
        System.out.println("\nShelter " + name + " listed a new pet for adoption!");
        pet.showPetDetails();
    }

    @Override
    public void showDetails() {
        System.out.println("\n(Shelter Account)");
        super.showDetails();
    }
}
