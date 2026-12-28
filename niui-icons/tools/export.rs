// Exports the CPUI icon catalog as Java enum constants.
use cpui_icons::{Category, IconName, Shape};
use std::{env, fmt::Write, fs};

fn constant(name: &str) -> String {
    let chars: Vec<_> = name.chars().collect();
    let mut out = String::new();
    for (index, ch) in chars.iter().copied().enumerate() {
        if index > 0
            && ch.is_ascii_uppercase()
            && (chars[index - 1].is_ascii_lowercase()
                || chars.get(index + 1).is_some_and(char::is_ascii_lowercase))
        {
            out.push('_');
        }
        out.push(ch.to_ascii_uppercase());
    }
    out
}

fn main() {
    let source =
        fs::read_to_string(env::args().nth(1).expect("path to cpui-icons/src/lib.rs")).unwrap();
    for icon in IconName::ALL {
        let mut geometry = String::new();
        for shape in &icon.shapes() {
            match shape {
                Shape::Line {
                    from: (x1, y1),
                    to: (x2, y2),
                } => write!(geometry, "L {x1} {y1} {x2} {y2};"),
                Shape::Circle {
                    center: (x, y),
                    radius,
                } => write!(geometry, "C {x} {y} {radius};"),
                Shape::Arc {
                    center: (x, y),
                    radius,
                    start,
                    end,
                } => {
                    write!(geometry, "A {x} {y} {radius} {start} {};", end - start)
                }
            }
            .unwrap();
        }
        let declaration = format!("    {} {{ \"", icon.name());
        let description = source
            .lines()
            .find_map(|line| line.strip_prefix(&declaration))
            .and_then(|line| line.split_once("\", ["))
            .map(|(description, _)| description)
            .expect("catalog description");
        println!("    /// {description}");
        let category = constant(&format!("{:?}", icon.category()));
        println!(
            "    {}(\"{}\", Category.{}, \"{}\", \"{}\"),",
            constant(icon.name()),
            icon.name(),
            category,
            icon.keywords().join("|"),
            geometry.trim_end_matches(';')
        );
    }
    println!(
        "    ;\n\n    /// Groups of related icons in the catalog.\n    public enum Category {{"
    );
    for category in Category::ALL {
        println!(
            "        /// {}.\n        {}({:?}),",
            category.name(),
            constant(&format!("{category:?}")),
            category.name()
        );
    }
    println!("        ;");
}
