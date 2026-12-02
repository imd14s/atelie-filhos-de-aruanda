import axios from 'axios';
import { useEffect, useState } from 'react';
import { UserService } from '../../services/UserService';
import type { User } from '../../types/user';
import { UserPlus, Shield, Trash2, Edit } from 'lucide-react';
import { MobileCard, MobileCardItem } from '../../components/ui/MobileCard';

export function TeamPage() {
    const [users, setUsers] = useState<User[]>([]);
    const [loading, setLoading] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [newUser, setNewUser] = useState({ 
        id: '', 
        name: '', 
        email: '', 
        password: '', 
        role: 'EMPLOYEE' as User['role'],
        cellphone: '',
        birthDate: '',
        gender: ''
    });
    const [isEditMode, setIsEditMode] = useState(false);

    useEffect(() => {
        loadUsers();
    }, []);

    const loadUsers = async () => {
        setLoading(true);
        try {
            const result = await UserService.getAll();
            // Exibe apenas membros da equipe (ADMIN e EMPLOYEE)
            const teamOnly = result.content.filter(_userItem => _userItem.role === 'ADMIN' || _userItem.role === 'EMPLOYEE');
            setUsers(teamOnly);
        } catch (error) {
            console.error('Erro ao carregar usuários', error);
        } finally {
            setLoading(false);
        }
    };

    const handleEdit = (user: User) => {
        setNewUser({ 
            ...user, 
            password: '',
            cellphone: user.cellphone || '',
            birthDate: user.birthDate || '',
            gender: user.gender || ''
        });
        setIsEditMode(true);
        setIsModalOpen(true);
    };

    const handleDelete = async (id: string) => {
        if (!confirm('Tem certeza que deseja remover este membro?')) return;
        try {
            await UserService.delete(id);
            loadUsers();
        } catch (error) {
            console.error('Erro ao excluir usuário', error);
            alert('Erro ao excluir usuário.');
        }
    };

    const handleSubmit = async (event: React.FormEvent) => {
        event.preventDefault();
        try {
            if (isEditMode && newUser.id) {
                await UserService.update(newUser.id, newUser);
            } else {
                await UserService.create(newUser);
            }
            setIsModalOpen(false);
            setNewUser({ id: '', name: '', email: '', password: '', role: 'EMPLOYEE', cellphone: '', birthDate: '', gender: '' });
            setIsEditMode(false);
            loadUsers();
        } catch (error: unknown) {
            console.error('Erro ao salvar usuário', error);
            if (axios.isAxiosError(error) && error.response?.status === 409) {
                alert('Este e-mail já está em uso por outro membro da equipe.');
            } else {
                alert(`Erro ao ${isEditMode ? 'atualizar' : 'criar'} usuário.`);
            }
        }
    };

    return (
        <div className="space-y-6">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h1 data-testid="team-title" className="text-2xl font-bold text-gray-800">Equipe</h1>
                    <p className="text-gray-500">Gerencie quem tem acesso à loja</p>
                </div>
<button
  name="add-member"
  onClick={() => { setIsEditMode(false); setNewUser({ id: '', name: '', email: '', password: '', role: 'EMPLOYEE', cellphone: '', birthDate: '', gender: '' }); setIsModalOpen(true); }}
  className="flex min-h-11 w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-white transition hover:bg-indigo-700 sm:w-auto"
>
  <UserPlus size={20} />
  Convidar Membro
</button>
            </div>

            <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
                {loading ? (
                    <div className="p-8 text-center text-gray-500">Carregando equipe...</div>
                ) : (
                    <div className="overflow-x-auto">
                    <table className="hidden w-full min-w-[640px] text-left md:table">
                        <thead className="bg-gray-50 border-b">
                            <tr>
                                <th className="p-4 text-sm font-semibold text-gray-600">Nome</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Email</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Função</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Status</th>
                                <th className="p-4 text-sm font-semibold text-gray-600 text-right">Ações</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-100">
                            {users.length === 0 ? (
                                <tr>
                                    <td colSpan={5} className="p-8 text-center text-gray-500 italic">
                                        Nenhum membro da equipe encontrado.
                                    </td>
                                </tr>
                            ) : (
                                users.map((user) => (
                                    <tr key={user.id} className="hover:bg-gray-50 transition">
                                        <td className="p-4 font-medium text-gray-800 flex items-center gap-3">
                                            <div className="w-8 h-8 rounded-full bg-indigo-100 flex items-center justify-center text-indigo-700 font-bold">
                                                {user.name?.charAt(0) || '?'}
                                            </div>
                                            {user.name}
                                        </td>
                                        <td className="p-4 text-gray-600">{user.email}</td>
                                        <td className="p-4">
                                            <span className={`px-2 py-1 rounded-full text-xs font-bold flex items-center gap-1 w-fit ${user.role === 'ADMIN' ? 'bg-purple-100 text-purple-700' :
                                                user.role === 'EMPLOYEE' ? 'bg-blue-100 text-blue-700' :
                                                    'bg-gray-100 text-gray-700'
                                                }`}>
                                                <Shield size={12} />
                                                {user.role}
                                            </span>
                                        </td>
                                        <td className="p-4 text-sm text-gray-500">
                                            {user.active ? <span className="text-green-600">Ativo</span> : <span className="text-red-500">Inativo</span>}
                                        </td>
<td className="p-4 text-right">
  <button
    name="edit-member"
    onClick={() => handleEdit(user)}
    className="inline-flex h-11 w-11 items-center justify-center text-gray-400 hover:text-indigo-600 transition lucide-edit"
    data-testid="edit-member"
    aria-label={`Editar ${user.name}`}
  >
    <Edit size={18} className="lucide lucide-edit" />
  </button>
  <button
    name="delete-member"
    onClick={() => handleDelete(user.id)}
    className="inline-flex h-11 w-11 items-center justify-center text-gray-400 hover:text-red-600 transition lucide-trash"
    data-testid="delete-member"
    aria-label={`Remover ${user.name}`}
  >
    <Trash2 size={18} className="lucide lucide-trash" />
  </button>
</td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                    <div className="divide-y divide-gray-100 md:hidden">
                        {users.length === 0 && (
                            <p className="p-8 text-center text-sm italic text-gray-500">Nenhum membro da equipe encontrado.</p>
                        )}
                        {users.map((user) => (
                            <MobileCard
                                key={user.id}
                                title={user.name}
                                subtitle={user.email}
                                icon={<Shield size={18} />}
                                status={
                                    <span className={`rounded-full px-2 py-1 text-[10px] font-bold uppercase ${user.role === 'ADMIN' ? 'bg-purple-100 text-purple-700' : 'bg-blue-100 text-blue-700'}`}>
                                        {user.role}
                                    </span>
                                }
                                actions={
                                    <div className="flex w-full items-center justify-between">
                                        <span className={`text-xs font-semibold ${user.active ? 'text-green-600' : 'text-red-500'}`}>
                                            {user.active ? 'Ativo' : 'Inativo'}
                                        </span>
                                        <div className="flex gap-1">
                                            <button
                                                onClick={() => handleEdit(user)}
                                                className="inline-flex h-11 w-11 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                                                aria-label={`Editar ${user.name}`}
                                            >
                                                <Edit size={18} />
                                            </button>
                                            <button
                                                onClick={() => handleDelete(user.id)}
                                                className="inline-flex h-11 w-11 items-center justify-center rounded-lg text-gray-500 hover:bg-red-50 hover:text-red-600"
                                                aria-label={`Remover ${user.name}`}
                                            >
                                                <Trash2 size={18} />
                                            </button>
                                        </div>
                                    </div>
                                }
                            >
                                <MobileCardItem label="Função" value={user.role === 'ADMIN' ? 'Administrador' : 'Funcionário'} />
                            </MobileCard>
                        ))}
                    </div>
                    </div>
                )}
            </div>

            {isModalOpen && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-3 pt-[calc(0.75rem+env(safe-area-inset-top))] pb-[calc(0.75rem+env(safe-area-inset-bottom))]">
                    <div className="max-h-[calc(100dvh-1.5rem-env(safe-area-inset-top)-env(safe-area-inset-bottom))] w-full max-w-md overflow-y-auto rounded-lg bg-white p-4 shadow-lg sm:p-6">
                        <h2 className="text-xl font-bold mb-4">{isEditMode ? 'Editar Membro' : 'Adicionar Membro'}</h2>
                        <form onSubmit={handleSubmit} className="space-y-4">
      <div>
        <label className="block text-sm font-medium text-gray-700">Nome</label>
        <input
          type="text"
          name="name"
          data-testid="member-name"
          required
          className="w-full border rounded p-2"
          value={newUser.name}
          onChange={(event) => setNewUser({ ...newUser, name: event.target.value })}
        />
      </div>
      <div>
        <label className="block text-sm font-medium text-gray-700">Email</label>
        <input
          type="email"
          name="email"
          data-testid="member-email"
          required
          className="w-full border rounded p-2"
          value={newUser.email}
          onChange={(event) => setNewUser({ ...newUser, email: event.target.value })}
        />
      </div>
      {!isEditMode && (
        <div>
          <label className="block text-sm font-medium text-gray-700">Senha</label>
          <input
            type="password"
            name="password"
            data-testid="member-password"
            required
            className="w-full border rounded p-2"
            value={newUser.password}
            onChange={(event) => setNewUser({ ...newUser, password: event.target.value })}
          />
        </div>
      )}
      <div>
        <label className="block text-sm font-medium text-gray-700">Celular</label>
        <input
          type="text"
          name="cellphone"
          data-testid="member-cellphone"
          className="w-full border rounded p-2"
          placeholder="(00) 00000-0000"
          value={newUser.cellphone}
          onChange={(event) => setNewUser({ ...newUser, cellphone: event.target.value })}
        />
      </div>
      <div>
        <label className="block text-sm font-medium text-gray-700">Data de Nascimento</label>
        <input
          type="date"
          name="birthDate"
          data-testid="member-birthDate"
          className="w-full border rounded p-2"
          value={newUser.birthDate}
          onChange={(event) => setNewUser({ ...newUser, birthDate: event.target.value })}
        />
      </div>
      <div>
        <label className="block text-sm font-medium text-gray-700">Gênero</label>
        <select
          name="gender"
          data-testid="member-gender"
          className="w-full border rounded p-2"
          value={newUser.gender}
          onChange={(event) => setNewUser({ ...newUser, gender: event.target.value })}
        >
          <option value="">Selecione...</option>
          <option value="Feminino">Feminino</option>
          <option value="Masculino">Masculino</option>
          <option value="Não-binário">Não-binário</option>
          <option value="Mulher Trans">Mulher Trans</option>
          <option value="Homem Trans">Homem Trans</option>
          <option value="Outro">Outro</option>
          <option value="Prefiro não responder">Prefiro não responder</option>
        </select>
      </div>
      <div>
        <label className="block text-sm font-medium text-gray-700">Função</label>
        <select
          name="role"
          data-testid="member-role"
          className="w-full border rounded p-2"
          value={newUser.role}
          onChange={(event) => setNewUser({ ...newUser, role: event.target.value as User['role'] })}
        >
          <option value="EMPLOYEE">Funcionário</option>
          <option value="ADMIN">Administrador</option>
        </select>
      </div>
                            <div className="mt-4 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
<button
  type="button"
  name="cancel"
  onClick={() => setIsModalOpen(false)}
  className="min-h-11 rounded px-4 py-2 text-gray-600 hover:bg-gray-100"
>
  Cancelar
</button>
<button
  type="submit"
  name="submit"
  className="min-h-11 rounded bg-indigo-600 px-4 py-2 text-white hover:bg-indigo-700"
>
  {isEditMode ? 'Atualizar' : 'Salvar'}
</button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}
