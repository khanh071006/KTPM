export const columnsDataDevelopment = [
    {
      Header: "Tên",
      accessor: "name",
    },
    {
      Header: "Công nghệ",
      accessor: "tech",
    },
    {
      Header: "Ngày",
      accessor: "date",
    },
    {
      Header: "Tiến độ",
      accessor: "progress",
    },
  ];
  
  export const columnsDataCheck = [
    {
      Header: "Tên",
      accessor: "name",
    },
    {
      Header: "Tiến độ",
      accessor: "progress",
    },
    {
      Header: "Số lượng",
      accessor: "quantity",
    },
    {
      Header: "Ngày",
      accessor: "date",
    },
  ];
  
  export const columnsDataColumns = [
    {
      Header: "ID",
      accessor: "id",
    },
    {
      Header: "Tên đăng nhập",
      accessor: "name",
    },
    {
      Header: "HỌ TÊN",
      accessor: "fullName",
    },
    {
      Header: "CĂN HỘ",
      accessor: "apartmentNumbers",
    },
    {
      Header: "QUAN HỆ CHỦ HỘ",
      accessor: "relationshipToHead",
    },
    {
      Header: "Vai trò",
      accessor: "role",
    },
    {
        Header: "Số điện thoại",
        accessor: "phone",
      },
    {
        Header: "EMAIL",
        accessor: "email"
      },
      {
        Header: "Trạng thái cư trú",
        accessor: "status"
      },
    {
      Header: "Trạng thái tài khoản",
      accessor: "activation"
    },

  ];
  
  export const columnsAppartmentDataColumns = [
    {
      Header: "ID",
      accessor: "id",
    },
    {
      Header: "Mã căn hộ",
      accessor: "apartmentNumber",
    },
    {
      Header: "Số phòng",
      accessor: "roomNumber",
    },
    {
      Header : "DIỆN TÍCH (m²)",
      accessor: "area",
    },
    {
      Header : "Tầng",
      accessor: "floor",
    },
    {
        Header : "Trạng thái",
        accessor: "status",
      },
      {
        Header : "Loại",
        accessor: "type",
      },
  ];
  
  export const columnsBillDataColumns = [
    {
      Header: "ID",
      accessor: "id",
    },
    {
      Header: "Mã căn hộ",
      accessor: "apartmentNumber",
    },
    {
      Header: "Loại hóa đơn",
      accessor: "billType",
    },
    {
      Header : "Số tiền (VND)",
      accessor: "amount",
    },
    {
      Header : "Hạn nộp",
      accessor: "dueDate",
    },
    {
      Header : "Mô tả",
      accessor: "description",
    },
    {
      Header : "Trạng thái",
      accessor: "status",
    },
    {
      Header : "Ngày tạo",
      accessor: "createdAt",
    },
  ];
  
  export const columnsDataComplex = [
    {
      Header: "Tên",
      accessor: "name",
    },
    {
      Header: "Trạng thái",
      accessor: "status",
    },
    {
      Header: "Ngày",
      accessor: "date",
    },
    {
      Header: "Tiến độ",
      accessor: "progress",
    },
  ];
  