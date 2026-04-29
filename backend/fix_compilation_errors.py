#!/usr/bin/env python3
"""
Script para corrigir erros de compilacao nas classes Affiliate e Product
Adiciona getters/setters explicitos onde Lombok nao gerou
"""
import os
import re

def fix_affiliate_model():
    """Corrige Affiliate.java - adiciona metodos getName() faltando"""
    file_path = "src/main/java/com/atelie/ecommerce/domain/affiliate/model/Affiliate.java"
    if not os.path.exists(file_path):
        print(f"  ARQUIVO NAO ENCONTRADO: {file_path}")
        return
    
    with open(file_path, 'r') as f:
        content = f.read()
    
    # Adicionar getName() e getName() se nao existirem
    if 'public String getName()' not in content:
        # Encontrar a posicao do metodo isActive() para inserir antes
        match = re.search(r'(    public boolean isActive\(\))', content)
        if match:
            insert_pos = match.start()
            new_methods = '''    public String getName() {
        return name;
    }

    public void setName(String affiliateName) {
        this.name = affiliateName;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID affiliateId) {
        this.id = affiliateId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime created) {
        this.createdAt = created;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updated) {
        this.updatedAt = updated;
    }

'''
            content = content[:insert_pos] + new_methods + content[insert_pos:]
            
            with open(file_path, 'w') as f:
                f.write(content)
            print(f"  OK: Affiliate.java corrigido")

def fix_affiliate_entity():
    """Corrige AffiliateEntity.java - adiciona getters/setters faltando"""
    file_path = "src/main/java/com/atelie/ecommerce/infrastructure/persistence/affiliate/entity/AffiliateEntity.java"
    if not os.path.exists(file_path):
        print(f"  ARQUIVO NAO ENCONTRADO: {file_path}")
        return
    
    with open(file_path, 'r') as f:
        content = f.read()
    
    # Verificar se ja tem os metodos necessarios
    has_getName = 'public String getName()' in content
    has_setName = 'public void setName(' in content
    has_getEmail = 'public String getEmail()' in content
    has_setEmail = 'public void setEmail(' in content
    
    if not has_getName or not has_setName:
        # Encontrar o final da classe (antes de @PrePersist)
        match = re.search(r'(    @PrePersist)', content)
        if match:
            insert_pos = match.start()
            new_methods = '''
    public String getName() {
        return name;
    }

    public void setName(String affiliateName) {
        this.name = affiliateName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String affiliateEmail) {
        this.email = affiliateEmail;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID affiliateUserId) {
        this.userId = affiliateUserId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String affiliateCode) {
        this.code = affiliateCode;
    }

'''
            content = content[:insert_pos] + new_methods + content[insert_pos:]
            
            with open(file_path, 'w') as f:
                f.write(content)
            print(f"  OK: AffiliateEntity.java corrigido")

def fix_product_variant():
    """Corrige ProductVariant.java - adiciona getName() faltando"""
    file_path = "src/main/java/com/atelie/ecommerce/domain/catalog/model/ProductVariant.java"
    if not os.path.exists(file_path):
        print(f"  ARQUIVO NAO ENCONTRADO: {file_path}")
        return
    
    with open(file_path, 'r') as f:
        content = f.read()
    
    # Verificar se getName ja existe (deve Ter pelo menos um getName())
    if 'public String getName()' not in content:
        # Encontrar o final da classe
        match = re.search(r'(^\})$)', content, re.MULTILINE)
        if match:
            insert_pos = match.start()
            new_method = '''
    public String getName() {
        return title;
    }

    public void setName(String variantName) {
        this.title = variantName;
    }
'''
            content = content[:insert_pos] + new_method + '\n' + content[insert_pos:]
            
            with open(file_path, 'w') as f:
                f.write(content)
            print(f"  OK: ProductVariant.java corrigido")

def fix_product_entity():
    """Corrige ProductEntity.java - remove metodo getTitle() duplicado"""
    file_path = "src/main/java/com/atelie/ecommerce/infrastructure/persistence/product/entity/ProductEntity.java"
    if not os.path.exists(file_path):
        print(f"  ARQUIVO NAO ENCONTRADO: {file_path}")
        return
    
    with open(file_path, 'r') as f:
        content = f.read()
    
    lines = content.split('\n')
    new_lines = []
    i = 0
    while i < len(lines):
        line = lines[i]
        # Pular linhas duplicadas de getTitle/setTitle
        if 'public String getTitle()' in line and i > 0 and 'getTitle' not in lines[i-1]:
            # Verificar se e duplicado
            if '// Compatibility' in lines[i-5:i]:
                i += 1
                continue
        if 'public void setTitle(' in line:
            i += 1
            continue
        new_lines.append(line)
        i += 1
    
    with open(file_path, 'w') as f:
        f.write('\n'.join(new_lines))
    print(f"  OK: ProductEntity.java verificado")

def fix_user_address():
    """Corrige UserAddress.java - adiciona construtor Default"""
    file_path = "src/main/java/com/atelie/ecommerce/domain/customer/model/UserAddress.java"
    if not os.path.exists(file_path):
        print(f"  ARQUIVO NAO ENCONTRADO: {file_path}")
        return
    
    with open(file_path, 'r') as f:
        content = f.read()
    
    # Verificar se tem construtor padrao
    if 'public UserAddress()' not in content:
        # Encontrar local apos campos
        match = re.search(r'(import lombok)', content)
        if match:
            # Encontrar final dos campos e adicionar construtor
            insert_pos = match.start()
            # Procurar primeiro metodo
            match2 = re.search(r'(\n    public|\n    public|\n    @)', content)
            if match2:
                insert_pos = match2.start()
                construtor = '''
    public UserAddress() {
    }
'''
                content = content[:insert_pos] + construtor + content[insert_pos:]
                
                with open(file_path, 'w') as f:
                    f.write(content)
                print(f"  OK: UserAddress.java corrigido")

def main():
    print("=== Corrige erros de compilacao ===")
    print()
    
    base_dir = "/home/imdias/workspace/AtelieFilhosDeAruanda-/backend"
    os.chdir(base_dir)
    
    fix_affiliate_model()
    fix_affiliate_entity()
    fix_product_variant()
    fix_user_address()
    
    print()
    print("=== Verificando compilacao ===")
    os.system("mvn compile -DskipTests -q 2>&1 | grep -E 'ERROR.*:' | wc -l")

if __name__ == "__main__":
    main()