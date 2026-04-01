INSERT INTO email_templates (id, slug, name, subject, content, automation_type, automation_description, is_active, created_at, updated_at)
VALUES (
    gen_random_uuid(),
    'BLOG_COMMENT_REPLY',
    'Resposta ao Comentário do Blog',
    'Ateliê Filhos de Aruanda: Resposta ao seu comentário!',
    'Olá {{user_name}},<br><br>Recebemos uma resposta ao seu comentário no post <b>{{article_title}}</b>!<br><br><b>Seu Comentário:</b><br>"{{comment_content}}"<br><br><b>Nossa Resposta:</b><br>{{reply_content}}<br><br>Ficamos felizes com sua interação! Confira o post completo aqui: <a href="{{article_link}}">{{article_title}}</a><br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda',
    'BLOG_COMMENT_REPLY',
    'Disparado quando um administrador responde a um comentário no blog através do Dashboard.',
    true,
    NOW(),
    NOW()
);
