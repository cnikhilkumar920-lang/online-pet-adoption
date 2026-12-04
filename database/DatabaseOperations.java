package database;

public interface DatabaseOperations<T> {
    void add(T item);
    void update(T item);
    void delete(int id);
    T getById(int id);
<<<<<<< HEAD
}
=======
}
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
