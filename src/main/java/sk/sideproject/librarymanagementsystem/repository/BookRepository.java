package sk.sideproject.librarymanagementsystem.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import sk.sideproject.librarymanagementsystem.entity.Book;

import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByTitle(String title);

    boolean existsByIsbn(String isbn);

    boolean existsByTitleAndIdNot(String title, Long id);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    @EntityGraph(attributePaths = "copies")
    @Query("select b from Book b where b.id = :id")
    Optional<Book> findDetailedById(@Param("id") Long id);
}
