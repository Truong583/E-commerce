package com.myapp.myapp.config;

import com.myapp.myapp.model.Category;
import com.myapp.myapp.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CatalogDataInitializer implements ApplicationRunner {

    private final CategoryRepository categoryRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ensureCategory("Menswear & Style", "menswear-style",
                "Tailored shirts, structured jackets, and minimalist menswear staples");
        ensureCategory("Tech & Setup", "tech-setup",
                "Desk hardware, studio lighting, and minimalist productivity accessories");
        ensureCategory("Audio & Gear", "audio-gear",
                "Headphones, speakers, and portable creator sound equipment");
        ensureCategory("Lifestyle & EDC", "lifestyle-edc",
                "Everyday carry gear and travel-ready essentials");
    }

    private void ensureCategory(String name, String slug, String description) {
        if (categoryRepository.findBySlugIgnoreCase(slug).isEmpty()) {
            Category category = new Category();
            category.setName(name);
            category.setSlug(slug);
            category.setDescription(description);
            categoryRepository.save(category);
        }
    }
}

