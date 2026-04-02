import os
import glob
import re

dir_path = 'src/test/java/com/atelie/ecommerce/application/service/catalog/product'
for file_path in glob.glob(dir_path + '/**/*.java', recursive=True):
    with open(file_path, 'r') as f:
        content = f.read()
    
    # saveProduct
    new_content = re.sub(r'saveProduct\(\s*([a-zA-Z0-9_]+)\s*\)', r'saveProduct(\1, null)', content)
    # updateProduct
    new_content = re.sub(r'updateProduct\(\s*([a-zA-Z0-9_]+)\s*,\s*([a-zA-Z0-9_]+)\s*\)', r'updateProduct(\1, \2, null)', new_content)
    
    # any other saveProduct
    new_content = new_content.replace('saveProduct(any(Product.class))', 'saveProduct(any(Product.class), any())')
    new_content = new_content.replace('updateProduct(eq(productId), any(Product.class))', 'updateProduct(eq(productId), any(Product.class), any())')
    
    if new_content != content:
        with open(file_path, 'w') as f:
            f.write(new_content)
            print("Fixed:", file_path)
