package tapm.fin.parser;

import tapm.fin.domain.Review;

import java.net.URI;
import java.util.List;

public interface ReviewParser {
    boolean supports(URI uri);
    String marketplace();
    List<Review> parse(String sourceUrl);
}

