import { useState, useEffect } from 'react';
import { User as UserIcon, CheckCircle, XCircle, Search, Loader2, Mail } from 'lucide-react';
import { UserService } from '../../services/UserService';
import type { User } from '../../types/user';
import { MobileCard, MobileCardItem } from '../../components/ui/MobileCard';

export function ClientsPage() {
    const [clients, setClients] = useState<User[]>([]);
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState('');

    useEffect(() => {
        const fetchClients = async () => {
            try {
                const result = await UserService.getAll({ role: 'CUSTOMER' });
                const customerOnly = result.content;
                setClients(customerOnly);
            } catch (error) {
                console.error("Erro ao carregar clientes:", error);
            } finally {
                setLoading(false);
            }
        };

        fetchClients();
    }, []);

    const filteredClients = clients.filter(_clientItem =>
        _clientItem.name.toLowerCase().includes(searchTerm.toLowerCase()) ||
        _clientItem.email.toLowerCase().includes(searchTerm.toLowerCase())
    );

    return (
        <div className="space-y-6">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h1 className="text-2xl font-bold text-gray-800">Gestão de Clientes</h1>
                    <p className="text-sm text-gray-500 mt-1">Lista de clientes cadastrados via Loja</p>
                </div>
            </div>

            <div className="bg-white p-4 rounded-xl shadow-sm border border-gray-100">
                <div className="relative max-w-md">
                    <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
                    <input
                        type="text"
                        placeholder="Buscar cliente..."
                        className="w-full pl-10 pr-4 py-2 border rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 text-base sm:text-sm"
                        value={searchTerm}
                        onChange={(event) => setSearchTerm(event.target.value)}
                    />
                </div>
            </div>

            <div className="bg-white rounded-xl shadow-sm border overflow-x-auto">
                {loading ? (
                    <div className="flex flex-col items-center justify-center p-12 space-y-4">
                        <Loader2 className="w-8 h-8 text-indigo-600 animate-spin" />
                        <p className="text-sm text-gray-500">Carregando clientes...</p>
                    </div>
                ) : filteredClients.length > 0 ? (
                    <>
                    <table className="hidden w-full min-w-[720px] text-left md:table">
                        <thead className="bg-gray-50 border-b">
                            <tr>
                                <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Cliente</th>
                                <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">E-mail</th>
                                <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Newsletter</th>
                                <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Conta</th>
                                <th className="px-6 py-4 text-xs font-semibold text-gray-500 uppercase">Data de Cadastro</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y">
                            {filteredClients.map(_clientItem => (
                                <tr key={_clientItem.id} className="hover:bg-gray-50 transition-colors">
                                    <td className="px-6 py-4">
                                        <div className="flex items-center space-x-3">
                                            <div className="w-8 h-8 rounded-full bg-gray-200 flex items-center justify-center text-gray-600 overflow-hidden">
                                                {_clientItem.avatarUrl ? (
                                                    <img src={_clientItem.avatarUrl} alt={_clientItem.name} className="w-full h-full object-cover" />
                                                ) : (
                                                    <UserIcon size={16} />
                                                )}
                                            </div>
                                            <span className="text-sm font-medium text-gray-900">{_clientItem.name}</span>
                                        </div>
                                    </td>
                                    <td className="px-6 py-4">
                                        <div className="flex items-center space-x-2">
                                            <span className="text-sm text-gray-600">{_clientItem.email}</span>
                                            {_clientItem.active ? <CheckCircle size={14} className="text-green-500" /> : <XCircle size={14} className="text-red-400" />}
                                        </div>
                                    </td>
                                    <td className="px-6 py-4 text-center">
                                        <div className="flex justify-center">
                                            {_clientItem.subscribedNewsletter ? (
                                                <div className="group relative">
                                                    <Mail size={16} className="text-indigo-600 fill-indigo-100" />
                                                    <span className="absolute bottom-full left-1/2 -translate-x-1/2 mb-2 px-2 py-1 bg-gray-800 text-white text-[10px] rounded opacity-0 group-hover:opacity-100 transition-opacity whitespace-nowrap">Assinante</span>
                                                </div>
                                            ) : (
                                                <Mail size={16} className="text-gray-200" />
                                            )}
                                        </div>
                                    </td>
                                    <td className="px-6 py-4">
                                        <span className={`text-xs font-medium ${_clientItem.active ? 'text-green-600' : 'text-red-500'}`}>
                                            {_clientItem.active ? 'Ativa' : 'Inativa'}
                                        </span>
                                    </td>
                                    <td className="px-6 py-4 text-sm text-gray-500">
                                        {_clientItem.createdAt ? new Date(_clientItem.createdAt).toLocaleDateString('pt-BR') : 'N/A'}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                    <div className="divide-y divide-gray-100 md:hidden">
                        {filteredClients.map(_clientItem => (
                            <MobileCard
                                key={_clientItem.id}
                                title={_clientItem.name}
                                subtitle={_clientItem.email}
                                icon={
                                    _clientItem.avatarUrl ? (
                                        <img src={_clientItem.avatarUrl} alt={_clientItem.name} className="h-6 w-6 rounded-full object-cover" />
                                    ) : (
                                        <UserIcon size={18} />
                                    )
                                }
                                status={
                                    <span className={`text-[10px] font-bold uppercase ${_clientItem.active ? 'text-green-600' : 'text-red-500'}`}>
                                        {_clientItem.active ? 'Ativa' : 'Inativa'}
                                    </span>
                                }
                            >
                                <div className="space-y-1">
                                    <MobileCardItem
                                        label="Newsletter"
                                        value={_clientItem.subscribedNewsletter ? 'Assinante' : 'Não assina'}
                                    />
                                    <MobileCardItem
                                        label="Cadastro"
                                        value={_clientItem.createdAt ? new Date(_clientItem.createdAt).toLocaleDateString('pt-BR') : 'N/A'}
                                    />
                                </div>
                            </MobileCard>
                        ))}
                    </div>
                    </>
                ) : (
                    <div className="p-12 text-center text-gray-500">
                        Nenhum cliente encontrado.
                    </div>
                )}
            </div>
        </div>
    );
}
