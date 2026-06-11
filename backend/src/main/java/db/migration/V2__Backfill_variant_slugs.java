package db.migration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import com.atelie.ecommerce.core.util.SlugUtil;

/**
 * Backfill dos slugs das variantes (a coluna ja existe desde o V1, mas vinha
 * vazia) e criacao do indice unico. O slug e gerado a partir de
 * titulo + cor + tamanho, com desambiguacao por sufixo numerico em colisao.
 *
 * Escrita como migration Java (e nao SQL) porque o slugify exige normalizacao
 * de acentos e a dedup precisa de logica imperativa que o SQL puro nao resolve
 * bem. Reusa {@link SlugUtil}, a mesma logica usada em runtime.
 */
public class V2__Backfill_variant_slugs extends BaseJavaMigration {

	@Override
	public void migrate(Context context) throws Exception {
		Connection connection = context.getConnection();

		Set<String> usedSlugs = new HashSet<>();

		// Semeia o conjunto com slugs ja existentes (caso algum tenha sido gravado).
		try (Statement statement = connection.createStatement();
				ResultSet rows = statement.executeQuery(
						"SELECT slug FROM product_variants WHERE slug IS NOT NULL AND slug <> ''")) {
			while (rows.next()) {
				usedSlugs.add(rows.getString("slug"));
			}
		}

		// Gera slug para as variantes ainda sem um.
		try (Statement select = connection.createStatement();
				ResultSet rows = select.executeQuery(
						"SELECT id, title, color, size FROM product_variants WHERE slug IS NULL OR slug = ''");
				PreparedStatement update = connection
						.prepareStatement("UPDATE product_variants SET slug = ? WHERE id = ?")) {
			while (rows.next()) {
				String id = rows.getString("id");
				String base = SlugUtil.variantSlugBase(rows.getString("title"), rows.getString("color"),
						rows.getString("size"));
				if (base.isBlank()) {
					base = "produto-" + id.substring(0, 8);
				}
				String slug = ensureUnique(base, usedSlugs);
				usedSlugs.add(slug);

				update.setString(1, slug);
				update.setObject(2, java.util.UUID.fromString(id));
				update.executeUpdate();
			}
		}

		// Indice unico (idempotente). Em Postgres, multiplos NULL sao permitidos.
		try (Statement ddlStatement = connection.createStatement()) {
			ddlStatement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_variants_slug ON product_variants (slug)");
		}
	}

	private String ensureUnique(String base, Set<String> used) {
		if (!used.contains(base)) {
			return base;
		}
		int suffix = 2;
		String candidate = base + "-" + suffix;
		while (used.contains(candidate)) {
			suffix++;
			candidate = base + "-" + suffix;
		}
		return candidate;
	}
}
