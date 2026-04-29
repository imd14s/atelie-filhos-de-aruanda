#!/usr/bin/env python3
"""
Script para adicionar getters/setters as classes que usam Lombok
pois Lombok nao esta gerando os metodos corretamente.
"""
import os
import re

def get_java_fields(content, class_start):
    """Extrai campos privados de uma classe Java"""
    fields = []
    lines = content.split('\n')
    in_class = class_start
    
    for i, line in enumerate(lines[in_class:], start=in_class):
        line = line.strip()
        # Match: private Type name;
        match = re.match(r'private\s+(\w+(?:<[^>]+>)?)\s+(\w+);', line)
        if match:
            fields.append((match.group(1), match.group(2)))
        # Match: private final Type name;
        match2 = re.match(r'private\s+final\s+(\w+(?:<[^>]+>)?)\s+(\w+);', line)
        if match2:
            fields.append((match2.group(1), match2.group(2)))
    return fields

def add_getters_setters(file_path):
    """Adiciona getters e setters a uma classe Java"""
    with open(file_path, 'r') as f:
        content = f.read()
    
    # Encontrar onde inserir (antes do primeiro método ou final da classe)
    # Procurar a última chave de fechamento
    lines = content.split('\n')
    last_close = -1
    for i in range(len(lines)-1, -1, -1):
        if lines[i].strip() == '}' and not lines[i].startswith('//'):
            last_close = i
            break
    
    if last_close < 0:
        return False
    
    # Encontrar início dos campos (após anotações @Data, @Builder, etc)
    class_start = 0
    for i, line in enumerate(lines):
        if line.strip().startswith('public class'):
            class_start = i
            break
        if line.strip().startswith('class '):
            class_start = i
            break
    
    fields = get_java_fields(content, class_start)
    
    # Gerar getters e setters
    new_methods = '\n'
    for type_name, field_name in fields:
        # Determinar tipo Java
        java_type = type_name.replace('<', '<').replace('>', '>')
        field_cap = field_name[0].upper() + field_name[1:]
        
        # Getter
        if java_type == 'boolean':
            getter = f'''    public {java_type} {field_name}() {{
        return {field_name};
    }}
'''
        else:
            getter = f'''    public {java_type} get{field_cap}() {{
        return {field_name};
    }}
'''
        new_methods += getter
        
        # Setter (exceto para campos final)
        if 'final' not in lines[class_start:class_start+10]:
            setter = f'''    public void set{field_cap}({java_type} {field_name}) {{
        this.{field_name} = {field_name};
    }}
'''
            new_methods += setter
    
    # Inserir antes do fecha chave
    lines.insert(last_close, new_methods)
    content = '\n'.join(lines)
    
    # Adicionar builder() se usar @Builder
    if '@Builder' in content and 'public static' not in content.split('\n')[last_close-5:last_close]:
        # Encontrar onde inserir builder()
        insert_line = last_close
        class_name = os.path.basename(file_path).replace('.java', '')
        builder_code = f'''
    public static {class_name}Builder builder() {{
        return new {class_name}Builder();
    }}
'''
        lines.insert(insert_line, builder_code)
        lines.insert(insert_line + 1, new_methods)
        content = '\n'.join(lines)
    
    with open(file_path, 'w') as f:
        f.write(content)
    return True

def main():
    base = "/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/java"
    
    files_to_fix = [
        # Domain models
        f"{base}/com/atelie/ecommerce/domain/affiliate/model/Affiliate.java",
        f"{base}/com/atelie/ecommerce/domain/affiliate/model/AffiliateCoupon.java",
        f"{base}/com/atelie/ecommerce/domain/affiliate/model/AffiliateCommission.java",
        f"{base}/com/atelie/ecommerce/domain/affiliate/model/AffiliateSupportMessage.java",
        # Entities
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/affiliate/entity/AffiliateEntity.java",
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/affiliate/entity/AffiliateCouponEntity.java",
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/affiliate/entity/AffiliateCommissionEntity.java",
        f"{base}/com/atelie/ecommerce/infrastructure/persistence/affiliate/entity/AffiliateSupportMessageEntity.java",
    ]
    
    print("=== Adicionando getters/setters ===")
    for f in files_to_fix:
        if os.path.exists(f):
            if add_getters_setters(f):
                print(f"  OK: {os.path.basename(f)}")
            else:
                print(f"  FALHA: {os.path.basename(f)}")
        else:
            print(f"  NAO EXISTE: {f}")
    
    print("\n=== Verificando compilacao ===")
    os.system("cd /home/imdias/workspace/AtelieFilhosDeAruanda-/backend && mvn compile -DskipTests -q 2>&1 | grep -E 'cannot find symbol' | wc -l")

if __name__ == "__main__":
    main()