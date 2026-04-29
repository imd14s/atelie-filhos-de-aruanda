#!/usr/bin/env python3
"""
Script para refatoracao completa: name -> title
Em TODAS as classes do projeto.
"""
import os
import re

def refactor_file(file_path):
    """Refatora um arquivo Java: name -> title"""
    try:
        with open(file_path, 'r') as f:
            content = f.read()
        
        original = content
        
        # 1. Campo private String name; -> private String title;
        content = re.sub(r'private\s+String\s+name\s*;', 'private String title;', content)
        
        # 2. private final String name; -> private final String title;
        content = re.sub(r'private\s+final\s+String\s+name\s*;', 'private final String title;', content)
        
        # 3. @JsonProperty("title") com campo name - remover a anotacao
        content = re.sub(r'@JsonProperty\("title"\)\s*@NotBlank.*?\n\s*private String name;', 
                        '@NotBlank\n\tprivate String title;', content)
        content = re.sub(r'@JsonProperty\("title"\)\s*\n\s*private String name;', 
                        'private String title;', content)
        
        # 4. Metodos getName() -> getTitle() (exceto em classes que tem both)
        def replace_getter(match):
            method = match.group(0)
            # Substituir getName que retorna name
            if 'return name;' in method:
                return method.replace('getName', 'getTitle')
            return method
        
        content = re.sub(r'public\s+String\s+getName\(\)\s*\{[^}]*\}', replace_getter, content)
        
        # 5. Metodos setName() -> setTitle()
        def replace_setter(match):
            method = match.group(0)
            # Substituir setName que usa name
            if 'this.name =' in method:
                return method.replace('setName', 'setTitle').replace('this.name', 'this.title')
            return method
        
        content = re.sub(r'public\s+void\s+setName\([^)]+\)\s*\{[^}]*\}', replace_setter, content)
        
        # 6. Builder: name() -> title()
        def replace_builder_name(match):
            method = match.group(0)
            method = method.replace('.name(', '.title(')
            method = method.replace('this.name', 'this.title')
            return method
        
        content = re.sub(r'public\s+\w+Builder\s+name\([^)]*\)\s*\{[^}]*\}', replace_builder_name, content)
        
        # 7. Remover getTitle() duplicado se existir (Lombok gera)
        lines = content.split('\n')
        new_lines = []
        skip_next = False
        i = 0
        while i < len(lines):
            line = lines[i]
            # Pular getTitle() manual se Lombok vai gerar
            if 'public String getTitle()' in line and '@Data' in content:
                # Verificar se e redundante
                new_lines.append(line)
                i += 1
                continue
            # Pular metodos que so chamam outro (duplicados)
            if 'return getName();' in line and 'getTitle' in content:
                line = line.replace('getName()', 'getTitle()')
            new_lines.append(line)
            i += 1
        
        content = '\n'.join(new_lines)
        
        if content != original:
            with open(file_path, 'w') as f:
                f.write(content)
            return True
        return False
        
    except Exception as e:
        print(f"  ERRO em {file_path}: {e}")
        return False

def process_files():
    """Processa todos os arquivos Java"""
    base = "/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src"
    
    patterns = [
        "**/catalog/model/*.java",
        "**/catalog/dto/*.java",
        "**/catalog/entity/*.java",
        "**/persistence/product/*.java",
        "**/persistence/category/*.java",
    ]
    
    import glob
    
    files_to_process = []
    for pattern in patterns:
        for root in [f"{base}/main", f"{base}/test"]:
            for full_path in glob.glob(f"{root}/java/{pattern}", recursive=True):
                if 'entity' in full_path or 'model' in full_path or 'dto' in full_path:
                    files_to_process.append(full_path)
    
    # Tambem adicionar arquivos specficos
    specific_files = [
        f"{base}/main/java/com/atelie/ecommerce/domain/catalog/model/Product.java",
        f"{base}/main/java/com/atelie/ecommerce/domain/catalog/model/ProductVariant.java",
        f"{base}/main/java/com/atelie/ecommerce/domain/catalog/model/Category.java",
        f"{base}/main/java/com/atelie/ecommerce/application/dto/catalog/product/ProductCreateRequest.java",
        f"{base}/main/java/com/atelie/ecommerce/application/dto/catalog/product/ProductVariantResponse.java",
    ]
    files_to_process.extend(specific_files)
    
    files_to_process = list(set(files_to_process))  # Remover duplicados
    
    print(f"Encontrados {len(files_to_process)} arquivos para processar")
    print()
    
    fixed = 0
    for file_path in sorted(files_to_process):
        if os.path.exists(file_path):
            rel_path = file_path.replace(f"{base}/main/java/", "").replace(f"{base}/test/java/", "")
            if refactor_file(file_path):
                print(f"  OK: {rel_path}")
                fixed += 1
            else:
                print(f"  PULADO: {rel_path}")
    
    print(f"\n=== {fixed} arquivos refatorados ===")

if __name__ == "__main__":
    process_files()