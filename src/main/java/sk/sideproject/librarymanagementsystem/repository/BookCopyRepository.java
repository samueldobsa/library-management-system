package sk.sideproject.librarymanagementsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sk.sideproject.librarymanagementsystem.entity.BookCopy;

import java.util.List;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {

    List<BookCopy> findAllByBookIdOrderByIdAsc(Long bookId);
}
