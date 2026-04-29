#!/usr/bin/env python3
"""
Script para adicionar getters/setters manuais a TODAS as classes
que usam @Data ou @Builder do Lombok.
"""
import os
import re
import subprocess

def get_fields(content, class_start):
    """Extrai campos privados de uma classe Java"""
    fields = []
    lines = content.split('\n')
    
    for i, line in enumerate(lines[class_start:], start=class_start):
        stripped = line.strip()
        # Pular linhas de anotação
        if stripped.startswith('@') or stripped.startswith('//'):
            continue
        # Match: private Type name;
        match = re.match(r'private\s+([\w<>[\], ]+)\s+(\w+);', stripped)
        if match:
            type_name = match.group(1).strip()
            field_name = match.group(2)
            fields.append((type_name, field_name))
        # Match: private final Type name;
        match2 = re.match(r'private\s+final\s+([\w<>[\], ]+)\s+(\w+);', stripped)
        if match2:
            type_name = match2.group(1).strip()
            field_name = match2.group(2)
            fields.append((type_name, field_name))
    
    return fields

def add_getters_setters_to_file(file_path):
    """Adiciona getters/setters manuais a um arquivo Java"""
    try:
        with open(file_path, 'r') as f:
            content = f.read()
        
        if '@Data' not in content and '@Getter' not in content:
            return False
        
        # Encontrar onde inserir (antes do fecha chave da classe)
        lines = content.split('\n')
        
        # Encontrar início da classe
        class_start = 0
        for i, line in enumerate(lines):
            if 'public class' in line or 'class ' in line:
                class_start = i
                break
        
        # Encontrar último fecha chave da classe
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
        
        # Extrair nome da classe
        class_name = os.path.basename(file_path).replace('.java', '')
        
        # Verificar se já tem os getters manuais
        if 'public UUID getId()' in content:
            return False
        
        # Extrair campos
        fields = get_fields(content, class_start)
        
        # Gerar código
        new_methods = '\n    // Manual getters and setters\n'
        for type_name, field_name in fields:
            # Limpar tipo
            java_type = type_name.replace('<', '<').replace('>', '>').strip()
            
            # Getter
            if java_type == 'boolean':
                new_methods += f'''    public {java_type} {field_name}() {{
        return {field_name};
    }}
'''
            else:
                new_methods += f'''    public {java_type} get{field_name[0].upper()}{field_name[1:]}() {{
        return {field_name};
    }}
'''
            
            # Setter
            new_methods += f'''    public void set{field_name[0].upper()}{field_name[1:]}({java_type} {field_name}) {{
        this.{field_name} = {field_name};
    }}
'''
        
        # Inserir antes do fecha chave
        lines.insert(last_close, new_methods)
        content = '\n'.join(lines)
        
        with open(file_path, 'w') as f:
            f.write(content)
        
        return True
    except Exception as e:
        print(f"  ERRO em {file_path}: {e}")
        return False

def main():
    base = "/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/java"
    
    print("=== Buscando arquivos com @Data/@Builder ===")
    
    all_files = []
    for root, dirs, files in os.walk(base):
        for f in files:
            if f.endswith('.java'):
                path = os.path.join(root, f)
                try:
                    with open(path, 'r') as file:
                        content = file.read()
                        if '@Data' in content or ('@Getter' in content and '@Builder' in content):
                            all_files.append(path)
                except:
                    pass
    
    print(f"Encontrados {len(all_files)} arquivos")
    print()
    
    print("=== Adicionando getters/setters ===")
    fixed = 0
    for f in all_files:
        rel_path = f.replace(base + '/', '')
        if add_getters_setters_to_file(f):
            print(f"  OK: {rel_path}")
            fixed += 1
        else:
            print(f"  PULADO: {rel_path}")
    
    print()
    print(f"=== {fixed} arquivos corrigidos ===")
    
    print()
    print("=== Verificando compilacao ===")
    result = subprocess.run(
        ["mvn", "compile", "-DskipTests", "-Dcheckstyle.skip=true", "-Dpmd.skip=true"],
        capture_output=True, text=True,
        cwd="/home/imdias/workspace/AtelieFilhosDeAruanda-/backend"
    )
    
    errors = result.stderr.count("cannot find symbol")
    print(f"Erros restantes: {errors}")

if __name__ == "__main__":
    main()