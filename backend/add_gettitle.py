#!/usr/bin/env python3
"""
Adiciona getTitle() como método de compatibilidade em todas as classes
que usam getName() mas precisam de getTitle().
"""
import os
import re

def add_gettitle_method(file_path, getter_method="getName", title_field="name"):
    """Adiciona getTitle() a uma classe Java"""
    try:
        with open(file_path, 'r') as f:
            content = f.read()
        
        # Verificar se já tem getTitle
        if 'public String getTitle()' in content:
            return False
        
        # Encontrar posição para inserir (antes do último fecha classe)
        lines = content.split('\n')
        
        # Encontrar inicio da classe
        class_start = 0
        for i, line in enumerate(lines):
            if 'public class' in line or 'class ' in line:
                class_start = i
                break
        
        # Encontrar fecha chave da classe
        brace_count = 0
        class_start_brace = -1
        last_close = -1
        
        for i, line in enumerate(lines):
            if class_start_brace < 0 and ('public class' in line or 'class ' in line):
                class_start_brace = i
            brace_count += line.count('{')
            brace_count -= line.count('}')
            if brace_count == 0 and class_start_brace >= 0:
                last_close = i
                break
        
        if last_close < 0:
            return False
        
        # Gerar método getTitle()
        method = f'''
    public String getTitle() {{
        return {getter_method}();
    }}
'''
        lines.insert(last_close, method)
        content = '\n'.join(lines)
        
        with open(file_path, 'w') as f:
            f.write(content)
        
        return True
    except Exception as e:
        print(f"  ERRO em {file_path}: {e}")
        return False

def main():
    base = "/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/java"
    
    files_to_fix = {
        # Domain models
        f"{base}/com/atelie/ecommerce/domain/auth/model/User.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/domain/blog/model/BlogCategory.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/domain/marketing/model/EmailCampaign.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/domain/marketing/model/EmailTemplate.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/domain/subscription/model/SubscriptionPlan.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/domain/service/model/ServiceProvider.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/domain/payment/model/PaymentProvider.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/domain/catalog/model/Category.java": ("getName", "name"),
        
        # Entities
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/auth/entity/UserEntity.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/product/entity/ProductEntity.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/blog/BlogCategoryEntity.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/subscription/entity/SubscriptionPlanEntity.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/category/CategoryEntity.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/marketing/entity/EmailTemplateEntity.java": ("getName", "name"),
        
        # DTOs
        f"{base}/com/atelie/ecommerce/application/dto/auth/LoginResponse.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/application/dto/auth/RegisterRequest.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/application/dto/catalog/product/ProductCreateRequest.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/application/dto/catalog/product/ProductVariantResponse.java": ("getName", "name"),
        f"{base}/com/atelie/ecommerce/application/dto/blog/BlogCategoryRequest.java": ("getName", "name"),
    }
    
    print("=== Adicionando getTitle() ===")
    fixed = 0
    for file_path, (getter, field) in files_to_fix.items():
        if os.path.exists(file_path):
            rel_path = file_path.replace(base + '/', '')
            if add_gettitle_method(file_path, getter, field):
                print(f"  OK: {rel_path}")
                fixed += 1
            else:
                print(f"  PULADO: {rel_path}")
        else:
            print(f"  NAO ENCONTRADO: {file_path}")
    
    print(f"\n=== {fixed} arquivos corrigidos ===")

if __name__ == "__main__":
    main()